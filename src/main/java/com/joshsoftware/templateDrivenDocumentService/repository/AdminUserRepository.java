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

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

// Admin users. Never deleted (trg_admin_users_guard), only disabled.
public interface AdminUserRepository extends JpaRepository<AdminUser, UUID> {

    Optional<AdminUser> findByUsername(String username);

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
