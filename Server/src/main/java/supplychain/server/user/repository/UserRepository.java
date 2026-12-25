package supplychain.server.user.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;

public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * EF-USR-01: search by name or e-mail, optional filters; a null filter is ignored.
     *
     * @param pattern lowercase LIKE pattern, never null ("%" matches everyone). A null text parameter
     *                would reach PostgreSQL untyped, as bytea, and lower(bytea) does not exist.
     */
    @Query("""
            select u from User u
            where (:role is null or u.role = :role)
              and (:status is null or u.status = :status)
              and (:siteId is null or u.siteId = :siteId)
              and (lower(u.email) like :pattern
                   or lower(u.lastName) like :pattern
                   or lower(u.firstName) like :pattern)
            """)
    Page<User> search(@Param("pattern") String pattern,
                      @Param("role") Role role,
                      @Param("status") UserStatus status,
                      @Param("siteId") Long siteId,
                      Pageable pageable);

    /** For EF-USR-06 (unique e-mail, case-insensitive). */
    boolean existsByEmailIgnoreCase(String email);

    /** For EF-USR-05 (never deactivate or demote the last active administrator). */
    long countByRoleAndStatus(Role role, UserStatus status);
}
