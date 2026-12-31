package supplychain.server.auth.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import supplychain.server.auth.exception.WeakPasswordException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Rules for a new password (EF-AUTH-06): its length and a list of common passwords, nothing else. */
@Component
public class PasswordPolicy {

    private static final int MIN_LENGTH = 12;
    private static final int MAX_LENGTH = 128;

    private final Set<String> commonPasswords = loadCommonPasswords();

    /** @throws WeakPasswordException when the password is refused */
    public void check(String password) {
        int length = password.codePointCount(0, password.length());
        if (length < MIN_LENGTH) {
            throw new WeakPasswordException("The password must have at least " + MIN_LENGTH + " characters.");
        }
        if (length > MAX_LENGTH) {
            throw new WeakPasswordException("The password must have at most " + MAX_LENGTH + " characters.");
        }
        if (password.isBlank() || commonPasswords.contains(password.toLowerCase(Locale.ROOT))) {
            throw new WeakPasswordException("This password is too common. Choose another one.");
        }
    }

    /** One password per line, in lowercase: the comparison ignores the case. */
    private static Set<String> loadCommonPasswords() {
        try {
            return new ClassPathResource("common-passwords.txt").getContentAsString(StandardCharsets.UTF_8)
                    .lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("# "))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
