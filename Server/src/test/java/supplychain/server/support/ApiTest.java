package supplychain.server.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;
import supplychain.server.user.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/** Base of the API tests: whole application, H2 database, fake e-mails. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ApiTest.FakeMail.class)
public abstract class ApiTest {

    protected static final String PASSWORD = "Solvana-Dev-2026";

    /** Each user and each browser is new, so that the tests do not depend on each other. */
    private static final AtomicInteger SEQUENCE = new AtomicInteger();
    private static String passwordHash;

    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected FakeNotificationPort mail;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private MockMvc mvc;

    @TestConfiguration
    static class FakeMail {

        @Bean
        @Primary
        FakeNotificationPort fakeNotificationPort() {
            return new FakeNotificationPort();
        }
    }

    @BeforeEach
    void resetMail() {
        mail.reset();
    }

    protected User createUser(Role role, UserStatus status) {
        User user = userRepository.save(new User(newEmail(), "Test", "User", null, role,
                role == Role.PHARMACIST ? 1L : null,
                role == Role.REGIONAL_PLANNER ? 1L : null,
                role == Role.PARTNER ? 1L : null));
        if (passwordHash == null) {
            passwordHash = passwordEncoder.encode(PASSWORD);
        }
        jdbc.update("update users set status = ?, password_hash = ? where id = ?",
                status.name(), status == UserStatus.PENDING ? null : passwordHash, user.getId());
        return user;
    }

    protected User createActiveUser() {
        return createUser(Role.PHARMACIST, UserStatus.ACTIVE);
    }

    protected String newEmail() {
        return "user" + SEQUENCE.incrementAndGet() + "@supplychain.example";
    }

    protected Browser newBrowser() throws Exception {
        int n = SEQUENCE.incrementAndGet();
        return new Browser(mvc, "10.0." + n / 250 + "." + (n % 250 + 1));
    }

    protected Browser signedIn(User user) throws Exception {
        Browser browser = newBrowser();
        assertThat(browser.login(user.getEmail(), PASSWORD).getStatus()).isEqualTo(202);
        assertThat(browser.sendToken(mail.lastToken()).getStatus()).isEqualTo(200);
        return browser;
    }

    protected int countEvents(String action, User user) {
        return jdbc.queryForObject("select count(*) from audit_events where action = ? and actor_user_id = ?",
                Integer.class, action, user.getId());
    }

    /** Details of the last event of this kind done on the user, as JSON. */
    protected String lastDetails(String action, Long targetUserId) {
        return jdbc.queryForObject("""
                select details from audit_events where action = ? and target_id = ?
                order by id desc limit 1""", (row, n) -> new String(row.getBytes(1), StandardCharsets.UTF_8),
                action, targetUserId);
    }

    protected int countAlerts(String dedupKey) {
        return jdbc.queryForObject("select count(*) from alerts where dedup_key = ?", Integer.class, dedupKey);
    }

    protected int countLiveTokens(User user) {
        return jdbc.queryForObject("""
                select count(*) from account_tokens
                where user_id = ? and used_at is null and revoked_at is null""", Integer.class, user.getId());
    }

    protected static void assertUnauthorized(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getContentAsString()).contains("Authentication failed.");
    }
}
