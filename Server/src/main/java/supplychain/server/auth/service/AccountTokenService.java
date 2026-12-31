package supplychain.server.auth.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import supplychain.server.auth.domain.AccountToken;
import supplychain.server.auth.domain.TokenType;
import supplychain.server.auth.repository.AccountTokenRepository;
import supplychain.server.user.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

/** Creates and revokes the single-use tokens sent by e-mail, whatever their type (SEC-20). */
@Service
public class AccountTokenService {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();
    private final AccountTokenRepository accountTokenRepository;
    private final UserRepository userRepository;

    public AccountTokenService(AccountTokenRepository accountTokenRepository, UserRepository userRepository) {
        this.accountTokenRepository = accountTokenRepository;
        this.userRepository = userRepository;
    }

    /** The token to put in the e-mail. It exists only in memory: the database holds its hash. */
    public record NewToken(String value, String hash, Instant expiresAt) {

        /** Without the token, so that it never reaches a log (EF-AUD-03). */
        @Override
        public String toString() {
            return "NewToken[expiresAt=" + expiresAt + "]";
        }
    }

    /** Creates a token for the user, and revokes the previous one of the same type. */
    @Transactional
    public NewToken create(Long userId, TokenType type, Duration validity) {
        // Two requests for the same user at the same time would both insert a live token.
        userRepository.findByIdForUpdate(userId).orElseThrow();

        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        String value = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String hash = hash(value);

        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Instant expiresAt = now.plus(validity);
        accountTokenRepository.revokeLive(userId, type, now);
        accountTokenRepository.save(new AccountToken(userId, type, hash, now, expiresAt));
        return new NewToken(value, hash, expiresAt);
    }

    @Transactional
    public void revoke(Long userId, TokenType type) {
        accountTokenRepository.revokeLive(userId, type, Instant.now());
    }

    /** Revokes every link sent to the user. */
    @Transactional
    public void revokeAll(Long userId) {
        for (TokenType type : TokenType.values()) {
            revoke(userId, type);
        }
    }

    public static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java platform provides SHA-256", e);
        }
    }
}
