package supplychain.server.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import supplychain.server.auth.domain.AccountToken;
import supplychain.server.auth.domain.TokenType;

import java.time.Instant;
import java.util.Optional;

public interface AccountTokenRepository extends JpaRepository<AccountToken, Long> {

    Optional<AccountToken> findByTokenHashAndTokenType(String tokenHash, TokenType tokenType);

    /** A user has at most one live token per type (uq_tokens_one_live): call this before adding one. */
    @Modifying
    @Query("""
            update AccountToken t set t.revokedAt = :now
            where t.userId = :userId and t.tokenType = :type and t.usedAt is null and t.revokedAt is null
            """)
    void revokeLive(@Param("userId") Long userId, @Param("type") TokenType type, @Param("now") Instant now);

    /**
     * Checks the token and marks it as used in a single query: two requests sent at the
     * same time cannot both use it.
     *
     * @return 1 if the token was valid, otherwise 0
     */
    @Modifying
    @Query("""
            update AccountToken t set t.usedAt = :now
            where t.tokenHash = :tokenHash and t.userId = :userId and t.tokenType = :type
              and t.usedAt is null and t.revokedAt is null and t.expiresAt > :now
            """)
    int use(@Param("tokenHash") String tokenHash, @Param("userId") Long userId,
            @Param("type") TokenType type, @Param("now") Instant now);
}
