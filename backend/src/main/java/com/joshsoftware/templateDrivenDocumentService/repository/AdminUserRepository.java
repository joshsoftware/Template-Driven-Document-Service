package com.joshsoftware.templateDrivenDocumentService.repository;

import com.joshsoftware.templateDrivenDocumentService.entity.AdminUser;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminRole;
import com.joshsoftware.templateDrivenDocumentService.enums.AdminUserStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Admin users. Never deleted (trg_admin_users_guard), only disabled.
public interface AdminUserRepository extends JpaRepository<AdminUser, UUID> {

    Optional<AdminUser> findByUsername(String username);

    // Display names for a page of drafts, in one query
    List<AdminUser> findByUsernameIn(Collection<String> usernames);

    // email must be normalised (lower case), as stored
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AdminUser u where u.email = :email")
    Optional<AdminUser> lockByEmail(@Param("email") String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, UUID id);

    // Login bookkeeping is written with bulk updates: they skip @Version, so a login never makes a
    // user admin's pending edit of this user fail with USER_CHANGED. They clear the persistence context, so a later
    // read in the same transaction sees the new counts rather than a cached copy
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update AdminUser u set u.failedLoginCount = :count, u.lockedUntil = :lockedUntil where u.id = :id")
    void recordFailedLogin(@Param("id") UUID id, @Param("count") int count,
                           @Param("lockedUntil") OffsetDateTime lockedUntil);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update AdminUser u set u.failedLoginCount = 0, u.lockedUntil = null, u.lastLoginAt = :at where u.id = :id")
    void recordLogin(@Param("id") UUID id, @Param("at") OffsetDateTime at);

    boolean existsByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AdminUser u where u.username = :username")
    Optional<AdminUser> lockByUsername(@Param("username") String username);

    default long countActiveWithRole(AdminRole role) {
        return countWithStatusAndRole(AdminUserStatus.ACTIVE, role);
    }

    // Status is bound as a parameter: Hibernate writes enum literals with the Java type name, not the Postgres one
    @Query("select count(u) from AdminUser u join u.roles r where u.status = :status and r = :role")
    long countWithStatusAndRole(@Param("status") AdminUserStatus status, @Param("role") AdminRole role);

    // Serialises every change that could remove the last active USER_ADMIN (LLD v2 §4.6).
    // SHARE ROW EXCLUSIVE conflicts with itself, so two such changes never count at the same time.
    @Modifying
    @Query(nativeQuery = true, value = "LOCK TABLE admin_user_roles IN SHARE ROW EXCLUSIVE MODE")
    void lockRoles();

    // User list: username or display name contains the text, status in :statuses, and (when :role is set) has :role
    @Query(value = """
            select u from AdminUser u
            where (lower(u.username) like :pattern or lower(u.displayName) like :pattern)
              and u.status in :statuses
              and (:anyRole = true or :role member of u.roles)
            order by u.username
            """,
            countQuery = """
            select count(u) from AdminUser u
            where (lower(u.username) like :pattern or lower(u.displayName) like :pattern)
              and u.status in :statuses
              and (:anyRole = true or :role member of u.roles)
            """)
    Page<AdminUser> search(@Param("pattern") String pattern,
                           @Param("statuses") Collection<AdminUserStatus> statuses,
                           @Param("anyRole") boolean anyRole,
                           @Param("role") AdminRole role,
                           Pageable pageable);
}
