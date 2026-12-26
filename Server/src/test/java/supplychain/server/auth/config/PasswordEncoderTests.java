package supplychain.server.auth.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

/** SEC-01 */
class PasswordEncoderTests {

    private final PasswordEncoder encoder = new SecurityConfig().passwordEncoder();

    @Test
    void samePasswordGivesDifferentHashes() {
        assertThat(encoder.encode("same password")).isNotEqualTo(encoder.encode("same password"));
    }

    @Test
    void everyCharacterOfALongPasswordCounts() {
        String start = "é".repeat(127);
        String hash = encoder.encode(start + "a");

        assertThat(encoder.matches(start + "a", hash)).isTrue();
        assertThat(encoder.matches(start + "b", hash)).isFalse();
    }

    @Test
    void olderHashesStillWork() {
        String hash = "{bcrypt}" + new BCryptPasswordEncoder(4).encode("old password");

        assertThat(encoder.matches("old password", hash)).isTrue();
        assertThat(encoder.matches("other", hash)).isFalse();
    }
}
