package com.joshsoftware.templateDrivenDocumentService.service.admin.impl;

import com.joshsoftware.templateDrivenDocumentService.constants.AdminConstants;
import com.joshsoftware.templateDrivenDocumentService.dto.PageResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.CreateAdminUserRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.ResetPasswordRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.request.admin.UpdateAdminUserRequestDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.AdminUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.dto.response.admin.CurrentUserResponseDTO;
import com.joshsoftware.templateDrivenDocumentService.entity.AdminUser;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminUserStatus;
import com.joshsoftware.templateDrivenDocumentService.exception.EmailExistsException;
import com.joshsoftware.templateDrivenDocumentService.exception.InvalidStateTransitionException;
import com.joshsoftware.templateDrivenDocumentService.exception.LastUserAdminException;
import com.joshsoftware.templateDrivenDocumentService.exception.SelfRoleChangeException;
import com.joshsoftware.templateDrivenDocumentService.exception.UserChangedException;
import com.joshsoftware.templateDrivenDocumentService.exception.UserExistsException;
import com.joshsoftware.templateDrivenDocumentService.exception.UserNotFoundException;
import com.joshsoftware.templateDrivenDocumentService.exception.WeakPasswordException;
import com.joshsoftware.templateDrivenDocumentService.mapper.AdminDtoMapper;
import com.joshsoftware.templateDrivenDocumentService.repository.AdminUserRepository;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPasswordHasher;
import com.joshsoftware.templateDrivenDocumentService.security.admin.AdminPrincipal;
import com.joshsoftware.templateDrivenDocumentService.service.admin.AdminUserService;
import com.joshsoftware.templateDrivenDocumentService.util.EmailUtil;
import com.joshsoftware.templateDrivenDocumentService.util.MaskingUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

// Admin user management (Template Admin LLD v2 §1.5, §4.6).
// Every change that could remove the last active USER_ADMIN takes the admin_user_roles table lock first,
// then the user's row lock, so two such changes never count the user admins at the same time.
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private static final Pattern USERNAME = Pattern.compile(AdminConstants.USERNAME_PATTERN);
    private static final String USERNAME_UNIQUE = "uq_admin_users_username";
    private static final String EMAIL_UNIQUE = "uq_admin_users_email";

    private final AdminUserRepository adminUserRepository;
    private final AdminDtoMapper mapper;
    private final AdminPasswordHasher passwordHasher;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    @Override
    public CurrentUserResponseDTO me(AdminPrincipal principal) {
        return new CurrentUserResponseDTO(principal.username(), principal.displayName(), principal.email(),
                principal.roles(), principal.passwordChangeRequired());
    }

    @Override
    public PageResponseDTO<AdminUserResponseDTO> list(AdminUserStatus status, AdminRole role, String query,
                                                      int page, int size) {
        String pattern = "%" + (query == null ? "" : query.strip().toLowerCase(Locale.ROOT)) + "%";
        Set<AdminUserStatus> statuses = status == null ? EnumSet.allOf(AdminUserStatus.class) : EnumSet.of(status);
        // :role must be bound even when unused; any value will do
        AdminRole roleParam = role == null ? AdminRole.MAKER : role;
        return PageResponseDTO.of(adminUserRepository.search(pattern, statuses, role == null, roleParam,
                PageRequest.of(Math.max(page, 0), pageSize(size))), mapper::toAdminUser);
    }

    @Override
    public AdminUserResponseDTO get(String username) {
        return mapper.toAdminUser(adminUserRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException(username)));
    }

    @Override
    public AdminUserResponseDTO create(CreateAdminUserRequestDTO request, AdminPrincipal actor) {
        String username = request.getUsername().strip();
        String email = EmailUtil.normalize(request.getEmail());
        // Hash outside the transaction: BCrypt is slow on purpose
        String passwordHash = passwordHasher.hash(request.getInitialPassword());
        try {
            AdminUser saved = transactionTemplate.execute(status -> {
                if (adminUserRepository.existsByUsername(username)) {
                    throw new UserExistsException(username);
                }
                if (adminUserRepository.existsByEmail(email)) {
                    throw new EmailExistsException(MaskingUtil.maskEmail(email));
                }
                OffsetDateTime now = now();
                AdminUser user = new AdminUser();
                user.setUsername(username);
                user.setDisplayName(request.getDisplayName().strip());
                user.setEmail(email);
                setOneTimePassword(user, passwordHash, now);
                user.setStatus(AdminUserStatus.ACTIVE);
                user.getRoles().addAll(request.getRoles());
                user.setCreatedBy(actor.username());
                user.setCreatedAt(now);
                user.setUpdatedBy(actor.username());
                user.setUpdatedAt(now);
                return adminUserRepository.saveAndFlush(user);
            });
            log.info("[AdminUserServiceImpl#create] username={} roles={} by={}",
                    username, request.getRoles(), actor.username());
            return mapper.toAdminUser(Objects.requireNonNull(saved));
        } catch (DataIntegrityViolationException e) {
            if (mentions(e, USERNAME_UNIQUE)) {
                throw new UserExistsException(username);
            }
            if (mentions(e, EMAIL_UNIQUE)) {
                throw new EmailExistsException(MaskingUtil.maskEmail(email));
            }
            throw e;
        }
    }

    @Override
    public AdminUserResponseDTO update(String username, UpdateAdminUserRequestDTO request, AdminPrincipal actor) {
        Set<AdminRole> roles = request.getRoles().isEmpty() ? EnumSet.noneOf(AdminRole.class)
                : EnumSet.copyOf(request.getRoles());
        String email = EmailUtil.normalize(request.getEmail());
        AdminUser saved;
        try {
            saved = transactionTemplate.execute(status -> {
                adminUserRepository.lockRoles();
                AdminUser user = lock(username);
                if (AdminConstants.MIGRATION_USER.equals(user.getUsername())) {
                    throw new InvalidStateTransitionException("the migration system user cannot be changed");
                }
                if (!Objects.equals(user.getLockVersion(), request.getLockVersion())) {
                    throw new UserChangedException(username);
                }
                boolean rolesChange = !roles.equals(Set.copyOf(user.getRoles()));
                if (rolesChange && user.getUsername().equals(actor.username())) {
                    throw new SelfRoleChangeException(actor.username());
                }
                if (user.isActive() && user.getRoles().contains(AdminRole.USER_ADMIN)
                        && !roles.contains(AdminRole.USER_ADMIN)) {
                    requireAnotherUserAdmin(username);
                }
                if (adminUserRepository.existsByEmailAndIdNot(email, user.getId())) {
                    throw new EmailExistsException(MaskingUtil.maskEmail(email));
                }
                user.setDisplayName(request.getDisplayName().strip());
                user.setEmail(email);
                if (rolesChange) {
                    // Change the managed set in place, so Hibernate writes only the role rows that changed
                    user.getRoles().retainAll(roles);
                    user.getRoles().addAll(roles);
                }
                touch(user, actor.username());
                return adminUserRepository.saveAndFlush(user);
            });
        } catch (DataIntegrityViolationException e) {
            if (mentions(e, EMAIL_UNIQUE)) {
                throw new EmailExistsException(MaskingUtil.maskEmail(email));
            }
            throw e;
        }
        log.info("[AdminUserServiceImpl#update] username={} roles={} by={}", username, roles, actor.username());
        return mapper.toAdminUser(Objects.requireNonNull(saved));
    }

    @Override
    public AdminUserResponseDTO disable(String username, AdminPrincipal actor) {
        if (username.equals(actor.username())) {
            throw new SelfRoleChangeException(actor.username());
        }
        AdminUser saved = transactionTemplate.execute(status -> {
            adminUserRepository.lockRoles();
            AdminUser user = lock(username);
            if (!user.isActive()) {
                throw new InvalidStateTransitionException("admin user %s is already DISABLED".formatted(username));
            }
            if (user.getRoles().contains(AdminRole.USER_ADMIN)) {
                requireAnotherUserAdmin(username);
            }
            user.setStatus(AdminUserStatus.DISABLED);
            user.setDisabledAt(now());
            // Tokens issued before the disable must not come back to life if the user is enabled again
            user.setTokenVersion(user.getTokenVersion() + 1);
            touch(user, actor.username());
            return adminUserRepository.saveAndFlush(user);
        });
        log.info("[AdminUserServiceImpl#disable] username={} by={}", username, actor.username());
        return mapper.toAdminUser(Objects.requireNonNull(saved));
    }

    @Override
    public AdminUserResponseDTO enable(String username, AdminPrincipal actor) {
        AdminUser saved = transactionTemplate.execute(status -> {
            AdminUser user = lock(username);
            if (AdminConstants.MIGRATION_USER.equals(user.getUsername())) {
                throw new InvalidStateTransitionException("the migration system user cannot be enabled");
            }
            if (user.isActive()) {
                throw new InvalidStateTransitionException("admin user %s is already ACTIVE".formatted(username));
            }
            user.setStatus(AdminUserStatus.ACTIVE);
            user.setDisabledAt(null);
            touch(user, actor.username());
            return adminUserRepository.saveAndFlush(user);
        });
        log.info("[AdminUserServiceImpl#enable] username={} by={}", username, actor.username());
        return mapper.toAdminUser(Objects.requireNonNull(saved));
    }

    @Override
    public AdminUserResponseDTO resetPassword(String username, ResetPasswordRequestDTO request, AdminPrincipal actor) {
        String passwordHash = passwordHasher.hash(request.getNewPassword());
        AdminUser saved = transactionTemplate.execute(status -> {
            AdminUser user = lock(username);
            if (AdminConstants.MIGRATION_USER.equals(user.getUsername())) {
                throw new InvalidStateTransitionException("the migration system user never logs in");
            }
            setOneTimePassword(user, passwordHash, now());
            touch(user, actor.username());
            return adminUserRepository.saveAndFlush(user);
        });
        log.info("[AdminUserServiceImpl#resetPassword] username={} by={}", username, actor.username());
        return mapper.toAdminUser(Objects.requireNonNull(saved));
    }

    @Override
    public boolean bootstrapUserAdmin(String rawUsername, String rawEmail, String rawPassword) {
        String username = rawUsername.strip();
        if (!USERNAME.matcher(username).matches() || AdminConstants.MIGRATION_USER.equals(username)) {
            log.error("[AdminUserServiceImpl#bootstrapUserAdmin] bootstrap user admin name is not a valid username");
            return false;
        }
        String email = hasText(rawEmail) ? EmailUtil.normalize(rawEmail) : null;
        if (email != null && !email.matches(AdminConstants.EMAIL_PATTERN)) {
            log.error("[AdminUserServiceImpl#bootstrapUserAdmin] bootstrap email is not a valid email address");
            return false;
        }
        String passwordHash;
        try {
            passwordHash = hasText(rawPassword) ? passwordHasher.hash(rawPassword) : null;
        } catch (WeakPasswordException e) {
            log.error("[AdminUserServiceImpl#bootstrapUserAdmin] bootstrap password breaks the password rules: {}",
                    e.getMessage());
            return false;
        }
        Boolean changed = transactionTemplate.execute(status -> {
            adminUserRepository.lockRoles();
            if (adminUserRepository.countActiveWithRole(AdminRole.USER_ADMIN) > 0) {
                return false;
            }
            OffsetDateTime now = now();
            AdminUser user = adminUserRepository.lockByUsername(username).orElseGet(() -> {
                AdminUser created = new AdminUser();
                created.setUsername(username);
                created.setDisplayName(username);
                created.setCreatedBy(AdminConstants.BOOTSTRAP_ACTOR);
                created.setCreatedAt(now);
                return created;
            });
            if (email != null) {
                if (user.getId() != null ? adminUserRepository.existsByEmailAndIdNot(email, user.getId())
                        : adminUserRepository.existsByEmail(email)) {
                    log.error("[AdminUserServiceImpl#bootstrapUserAdmin] bootstrap email {} belongs to another user",
                            MaskingUtil.maskEmail(email));
                    status.setRollbackOnly();
                    return false;
                }
                user.setEmail(email);
            }
            if (passwordHash != null) {
                setOneTimePassword(user, passwordHash, now);
            }
            if (user.getEmail() == null || user.getPasswordHash() == null) {
                // A user admin nobody can log in as would not help: leave everything as it was
                log.error("[AdminUserServiceImpl#bootstrapUserAdmin] {} has no email or password: set "
                        + "tdds.admin.bootstrap-email and tdds.admin.bootstrap-password", username);
                status.setRollbackOnly();
                return false;
            }
            user.setStatus(AdminUserStatus.ACTIVE);
            user.setDisabledAt(null);
            user.getRoles().add(AdminRole.USER_ADMIN);
            touch(user, AdminConstants.BOOTSTRAP_ACTOR);
            adminUserRepository.saveAndFlush(user);
            return true;
        });
        if (Boolean.TRUE.equals(changed)) {
            log.warn("[AdminUserServiceImpl#bootstrapUserAdmin] made {} an ACTIVE USER_ADMIN; "
                    + "unset the tdds.admin.bootstrap-* settings now", username);
        }
        return Boolean.TRUE.equals(changed);
    }

    private AdminUser lock(String username) {
        return adminUserRepository.lockByUsername(username).orElseThrow(() -> new UserNotFoundException(username));
    }

    // Call with the admin_user_roles lock held
    private void requireAnotherUserAdmin(String username) {
        if (adminUserRepository.countActiveWithRole(AdminRole.USER_ADMIN) <= 1) {
            throw new LastUserAdminException(username);
        }
    }

    // A password a user admin (or the bootstrap) chose: the user must replace it, and their old tokens stop working.
    // Also lifts a login lock-out.
    private static void setOneTimePassword(AdminUser user, String passwordHash, OffsetDateTime now) {
        user.setPasswordHash(passwordHash);
        user.setPasswordChangeRequired(true);
        user.setPasswordChangedAt(now);
        user.setTokenVersion(user.getTokenVersion() + 1);
        user.setFailedLoginCount(0);
        user.setLockedUntil(null);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private void touch(AdminUser user, String actor) {
        user.setUpdatedBy(actor);
        user.setUpdatedAt(now());
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }

    private static int pageSize(int size) {
        return Math.min(Math.max(size, 1), AdminConstants.MAX_PAGE_SIZE);
    }

    private static boolean mentions(Throwable e, String constraint) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t.getMessage() != null && t.getMessage().contains(constraint)) {
                return true;
            }
        }
        return false;
    }
}
