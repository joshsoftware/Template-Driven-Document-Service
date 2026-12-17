package com.joshsoftware.templateDrivenDocumentService.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminUserStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

// An admin user and their roles (Template Admin LLD v2 §1.5, §2.1).
// Never deleted, only disabled; the username is fixed (trg_admin_users_guard) because every *_by column stores it.
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "admin_users")
public class AdminUser {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false, updatable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false, length = 150)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "admin_user_status")
    private AdminUserStatus status = AdminUserStatus.ACTIVE;

    // Small, read on every admin request: loaded with the user
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "admin_user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            foreignKey = @ForeignKey(name = "fk_admin_user_roles_user_id"))
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "role", nullable = false, columnDefinition = "admin_role")
    private Set<AdminRole> roles = EnumSet.noneOf(AdminRole.class);

    @Column(nullable = false, updatable = false, length = 100)
    private String createdBy;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(nullable = false, length = 100)
    private String updatedBy;

    @Column(nullable = false)
    private OffsetDateTime updatedAt;

    private OffsetDateTime disabledAt;

    // Login name, lower case; null until a USER_ADMIN sets one
    @Column(length = 254)
    private String email;

    // BCrypt hash only. Never serialised or logged (the entity is never returned by the API either)
    @JsonIgnore
    @Column(length = 100)
    private String passwordHash;

    // True after a USER_ADMIN (or the bootstrap) set the password: the user must change it first
    @Column(nullable = false)
    private boolean passwordChangeRequired;

    private OffsetDateTime passwordChangedAt;

    // Carried in every access token; raising it revokes all of this user's tokens
    @Column(nullable = false)
    private int tokenVersion;

    @Column(nullable = false)
    private int failedLoginCount;

    private OffsetDateTime lockedUntil;

    private OffsetDateTime lastLoginAt;

    @Version
    @Column(nullable = false)
    private Integer lockVersion;

    public boolean isActive() {
        return status == AdminUserStatus.ACTIVE;
    }
}
