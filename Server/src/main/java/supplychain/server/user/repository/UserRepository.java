package supplychain.server.user.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * search by name or e-mail, optional filters; a null filter is ignored.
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

    /** For the sign-in and the unique e-mail, case-insensitive */
    Optional<User> findByEmailIgnoreCase(String email);

    /** Loads the user and locks the row until the end of the transaction: sign-ins are handled one by one. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    @Query("select u.role from User u where u.id = :id")
    Optional<Role> findRoleById(@Param("id") Long id);

    /**
     * Locks every active administrator until the end of the transaction. Two administrators who
     * deactivate each other are handled one after the other: the second one sees the first change.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.role = :role and u.status = :status order by u.id")
    List<User> findByRoleAndStatusForUpdate(@Param("role") Role role, @Param("status") UserStatus status);

    /**
     * The sign-in columns are written by queries, not through the entity: a sign-in must not
     * change the version, or an administrator editing the user would get a false conflict.
     */
    @Modifying
    @Query("""
            update User u
            set u.failedLoginCount = :count, u.lastFailedLoginAt = :failedAt, u.lockedUntil = :lockedUntil
            where u.id = :id
            """)
    void saveLoginFailure(@Param("id") Long id, @Param("count") int count,
                          @Param("failedAt") Instant failedAt, @Param("lockedUntil") Instant lockedUntil);

    /** Right password: forgets the failures and the expired lock. */
    @Modifying
    @Query("update User u set u.failedLoginCount = 0, u.lockedUntil = null where u.id = :id")
    void resetLoginFailures(@Param("id") Long id);

    @Modifying
    @Query("update User u set u.lastLoginAt = :now where u.id = :id")
    void saveLastLogin(@Param("id") Long id, @Param("now") Instant now);
}
