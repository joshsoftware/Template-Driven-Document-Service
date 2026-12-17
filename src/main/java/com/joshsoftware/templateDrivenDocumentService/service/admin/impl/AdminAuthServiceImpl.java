package com.joshsoftware.templateDrivenDocumentService.service.admin.impl;

import com.joshsoftware.templateDrivenDocumentService.config.AdminProperties;
import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.ChangePasswordRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.LoginRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.CurrentUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.LoginResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.entity.AdminUser;
import com.joshsoftware.templateDrivenDocumentService.exception.CurrentPasswordIncorrectException;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidCredentialsException;
import com.joshsoftware.templateDrivenDocumentService.exception.UserNotFoundException;
import com.joshsoftware.templateDrivenDocumentService.exception.WeakPasswordException;
import com.joshsoftware.templateDrivenDocumentService.repository.AdminUserRepository;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPasswordHasher;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.security.admin.IssuedToken;
import com.joshsoftware.templateDrivenDocumentService.security.admin.JwtTokenProvider;
import com.joshsoftware.templateDrivenDocumentService.service.admin.AdminAuthService;
import com.joshsoftware.templateDrivenDocumentService.util.EmailUtil;
import com.joshsoftware.templateDrivenDocumentService.util.MaskingUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.Optional;

// Admin login (email + password -> access token) and password change.
// Passwords and tokens are never logged; emails only masked. Every failed login gives the same 401 and takes
// about as long (one BCrypt check), whatever the reason, so the endpoint can't be used to find registered emails.
// After login.max-failed-attempts wrong passwords in a row the user is locked out for login.lock-duration.
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuthServiceImpl implements AdminAuthService {

    private final AdminUserRepository adminUserRepository;
    private final AdminPasswordHasher passwordHasher;
    private final JwtTokenProvider tokenProvider;
    private final AdminProperties properties;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    // What the login transaction decided; the failure is thrown after it commits, so the failed-attempt count stays
    private record LoginOutcome(AdminUser user, String failure) {
    }

    @Override
    public LoginResponseDTO login(LoginRequestDTO request) {
        String email = EmailUtil.normalize(request.getEmail());
        String masked = MaskingUtil.maskEmail(email);
        log.info("[AdminAuthServiceImpl#login] start email={}", masked);
        // The row lock serialises logins of one user, so concurrent wrong guesses are all counted
        LoginOutcome outcome = Objects.requireNonNull(transactionTemplate.execute(status -> {
            Optional<AdminUser> found = adminUserRepository.lockByEmail(email);
            if (found.isEmpty()) {
                passwordHasher.spendCheckTime();
                return new LoginOutcome(null, "unknown email");
            }
            AdminUser user = found.get();
            OffsetDateTime now = now();
            if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
                passwordHasher.spendCheckTime();
                return new LoginOutcome(user, "locked out until " + user.getLockedUntil());
            }
            if (!passwordHasher.matches(request.getPassword(), user.getPasswordHash())) {
                return new LoginOutcome(user, recordFailure(user, now));
            }
            if (!user.isActive()) {
                return new LoginOutcome(user, "user is DISABLED");
            }
            adminUserRepository.recordLogin(user.getId(), now);
            return new LoginOutcome(user, null);
        }));
        if (outcome.failure() != null) {
            throw new InvalidCredentialsException("Login failed email=" + masked
                    + (outcome.user() == null ? "" : " username=" + outcome.user().getUsername())
                    + " reason=" + outcome.failure());
        }
        AdminUser user = outcome.user();
        log.info("[AdminAuthServiceImpl#login] end username={} passwordChangeRequired={}",
                user.getUsername(), user.isPasswordChangeRequired());
        return response(user, tokenProvider.issue(user.getUsername(), user.getTokenVersion()));
    }

    @Override
    public LoginResponseDTO changePassword(ChangePasswordRequestDTO request, AdminPrincipal principal) {
        log.info("[AdminAuthServiceImpl#changePassword] start username={}", principal.username());
        // Hash outside the transaction: BCrypt is slow on purpose
        String newHash = passwordHasher.hash(request.getNewPassword());
        AdminUser saved = Objects.requireNonNull(transactionTemplate.execute(status -> {
            AdminUser user = adminUserRepository.lockByUsername(principal.username())
                    .orElseThrow(() -> new UserNotFoundException(principal.username()));
            if (!passwordHasher.matches(request.getCurrentPassword(), user.getPasswordHash())) {
                throw new CurrentPasswordIncorrectException(user.getUsername());
            }
            if (passwordHasher.matches(request.getNewPassword(), user.getPasswordHash())) {
                throw new WeakPasswordException("same as the current password");
            }
            OffsetDateTime now = now();
            user.setPasswordHash(newHash);
            user.setPasswordChangeRequired(false);
            user.setPasswordChangedAt(now);
            // Every token issued with the old password stops working, on every device
            user.setTokenVersion(user.getTokenVersion() + 1);
            user.setUpdatedBy(user.getUsername());
            user.setUpdatedAt(now);
            return adminUserRepository.saveAndFlush(user);
        }));
        log.info("[AdminAuthServiceImpl#changePassword] end username={}", saved.getUsername());
        return response(saved, tokenProvider.issue(saved.getUsername(), saved.getTokenVersion()));
    }

    // Counts a wrong password, locking the user out once there are too many in a row. Returns the log reason.
    private String recordFailure(AdminUser user, OffsetDateTime now) {
        AdminProperties.Login rules = properties.login();
        int failures = user.getFailedLoginCount() + 1;
        if (failures >= rules.maxFailedAttempts()) {
            OffsetDateTime lockedUntil = now.plus(rules.lockDuration());
            adminUserRepository.recordFailedLogin(user.getId(), 0, lockedUntil);
            log.warn("[AdminAuthServiceImpl#login] username={} locked out until {} after {} failed logins",
                    user.getUsername(), lockedUntil, failures);
            return "wrong password, now locked out";
        }
        adminUserRepository.recordFailedLogin(user.getId(), failures, null);
        return "wrong password (" + failures + " in a row)";
    }

    private static LoginResponseDTO response(AdminUser user, IssuedToken token) {
        CurrentUserResponseDTO current = new CurrentUserResponseDTO(user.getUsername(), user.getDisplayName(),
                user.getEmail(), user.getRoles(), user.isPasswordChangeRequired());
        return new LoginResponseDTO(token.value(), AdminConstants.TOKEN_TYPE, token.expiresAt(), current);
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }
}
