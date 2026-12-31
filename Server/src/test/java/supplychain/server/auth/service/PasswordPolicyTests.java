package supplychain.server.auth.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import supplychain.server.auth.exception.WeakPasswordException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** EF-AUTH-06 */
class PasswordPolicyTests {

    private final PasswordPolicy policy = new PasswordPolicy();

    @ParameterizedTest
    @ValueSource(strings = {"", "elevenchars", "Password1234", "MOTDEPASSE123", "            "})
    void refuses(String password) {
        assertThatThrownBy(() -> policy.check(password)).isInstanceOf(WeakPasswordException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"twelve chars", "Solvana-Dev-2026", "pharmacie du canal"})
    void accepts(String password) {
        assertThatCode(() -> policy.check(password)).doesNotThrowAnyException();
    }

    @Test
    void acceptsAtMost128Characters() {
        assertThatCode(() -> policy.check("é".repeat(128))).doesNotThrowAnyException();
        assertThatThrownBy(() -> policy.check("é".repeat(129))).isInstanceOf(WeakPasswordException.class);
    }
}
