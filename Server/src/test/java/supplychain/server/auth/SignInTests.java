package supplychain.server.auth;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import supplychain.server.support.ApiTest;
import supplychain.server.support.Browser;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** Test scenarios of ADR 0001. The number of each scenario is in its comment. */
class SignInTests extends ApiTest {

    private static final String ME = "/api/v1/auth/me";
    private static final String WRONG_TOKEN = "A".repeat(43);

    /** 1 */
    @Test
    void wrongPasswordIsRefused() throws Exception {
        User user = createActiveUser();

        assertUnauthorized(newBrowser().login(user.getEmail(), "wrong"));

        assertThat(countEvents("LOGIN_FAILURE", user)).isEqualTo(1);
        assertThat(countLiveTokens(user)).isZero();
        assertThat(mail.messages()).isEmpty();
    }

    /** 2 */
    @Test
    void unknownEmailGetsTheSameAnswerAsWrongPassword() throws Exception {
        MockHttpServletResponse wrong = newBrowser().login(createActiveUser().getEmail(), "wrong");
        MockHttpServletResponse unknown = newBrowser().login("nobody@supplychain.example", "wrong");

        assertUnauthorized(unknown);
        assertThat(unknown.getContentAsString()).isEqualTo(wrong.getContentAsString());
    }

    /** 3 */
    @ParameterizedTest
    @EnumSource(value = UserStatus.class, names = {"PENDING", "INACTIVE"})
    void accountThatIsNotActiveIsRefused(UserStatus status) throws Exception {
        User user = createUser(Role.PHARMACIST, status);

        assertUnauthorized(newBrowser().login(user.getEmail(), PASSWORD));

        assertThat(mail.messages()).isEmpty();
    }

    /** 4 */
    @Test
    void fiveWrongPasswordsLockTheAccount() throws Exception {
        User user = createActiveUser();
        Browser browser = newBrowser();
        for (int i = 0; i < 5; i++) {
            assertUnauthorized(browser.login(user.getEmail(), "wrong"));
        }

        assertUnauthorized(browser.login(user.getEmail(), PASSWORD));

        assertThat(countEvents("ACCOUNT_LOCKED", user)).isEqualTo(1);
        assertThat(countAlerts("SECURITY:USER:" + user.getId())).isEqualTo(1);
    }

    @Test
    void theLockEndsByItself() throws Exception {
        User user = createActiveUser();
        jdbc.update("update users set failed_login_count = 5, locked_until = ? where id = ?",
                Timestamp.from(Instant.now().minusSeconds(1)), user.getId());

        assertUnauthorized(newBrowser().login(user.getEmail(), "wrong"));

        assertThat(newBrowser().login(user.getEmail(), PASSWORD).getStatus()).isEqualTo(202);
    }

    @Test
    void twentyFailuresBlockTheAddress() throws Exception {
        User user = createActiveUser();
        Browser browser = newBrowser();
        for (int i = 0; i < 20; i++) {
            assertUnauthorized(browser.login("nobody@supplychain.example", "wrong"));
        }

        MockHttpServletResponse blocked = browser.login(user.getEmail(), PASSWORD);

        assertThat(blocked.getStatus()).isEqualTo(429);
        assertThat(Integer.parseInt(blocked.getHeader("Retry-After"))).isBetween(1, 15 * 60 + 1);
        assertThat(newBrowser().login(user.getEmail(), PASSWORD).getStatus()).isEqualTo(202);
    }

    /** 5 */
    @Test
    void rightPasswordSendsTheLinkButDoesNotSignIn() throws Exception {
        User user = createActiveUser();
        Browser browser = newBrowser();

        MockHttpServletResponse response = browser.login(user.getEmail().toUpperCase(), PASSWORD);

        assertThat(response.getStatus()).isEqualTo(202);
        assertThat(response.getContentAsString()).contains("expiresAt");
        assertThat(mail.messages()).hasSize(1);
        assertThat(mail.messages().getFirst().to()).isEqualTo(user.getEmail());
        String hash = jdbc.queryForObject(
                "select token_hash from account_tokens where user_id = ?", String.class, user.getId());
        assertThat(hash).matches("[0-9a-f]{64}").isNotEqualTo(mail.lastToken());
        assertUnauthorized(browser.get(ME));
    }

    /** 6 */
    @Test
    void rightTokenSignsIn() throws Exception {
        User user = createActiveUser();
        Browser browser = newBrowser();
        browser.login(user.getEmail(), PASSWORD);
        String pendingSession = browser.sessionCookie().getValue();

        MockHttpServletResponse response = browser.sendToken(mail.lastToken());

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).contains(user.getEmail()).doesNotContain("assword");
        assertThat(browser.sessionCookie().getValue()).isNotEqualTo(pendingSession);
        assertThat(browser.get(ME).getContentAsString()).isEqualTo(response.getContentAsString());
        assertThat(countEvents("LOGIN_SUCCESS", user)).isEqualTo(1);
    }

    /** 7 */
    @Test
    void tokenWorksOnlyOnce() throws Exception {
        Browser browser = signedIn(createActiveUser());

        assertUnauthorized(browser.sendToken(mail.lastToken()));
    }

    /** 8 */
    @Test
    void expiredTokenIsRefused() throws Exception {
        User user = createActiveUser();
        Browser browser = newBrowser();
        browser.login(user.getEmail(), PASSWORD);
        jdbc.update("update account_tokens set expires_at = ? where user_id = ?",
                Timestamp.from(Instant.now().minusSeconds(1)), user.getId());

        assertUnauthorized(browser.sendToken(mail.lastToken()));
    }

    /** 9 */
    @Test
    void tokenIsRefusedInAnotherSession() throws Exception {
        Browser browser = newBrowser();
        Browser other = newBrowser();
        other.login(createActiveUser().getEmail(), PASSWORD);
        browser.login(createActiveUser().getEmail(), PASSWORD);
        String token = mail.lastToken();

        assertUnauthorized(other.sendToken(token));
        assertUnauthorized(newBrowser().sendToken(token));

        assertThat(browser.sendToken(token).getStatus()).isEqualTo(200);
    }

    /** 10 */
    @Test
    void fiveWrongTokensCancelTheSignIn() throws Exception {
        User user = createActiveUser();
        Browser browser = newBrowser();
        browser.login(user.getEmail(), PASSWORD);
        for (int i = 0; i < 5; i++) {
            assertUnauthorized(browser.sendToken(WRONG_TOKEN));
        }

        assertUnauthorized(browser.sendToken(mail.lastToken()));

        assertThat(countLiveTokens(user)).isZero();
        assertThat(countEvents("MFA_FAILURE", user)).isEqualTo(5);
    }

    /** 11 */
    @Test
    void resendIsRefusedTooSoon() throws Exception {
        Browser browser = newBrowser();
        browser.login(createActiveUser().getEmail(), PASSWORD);

        MockHttpServletResponse response = browser.post("/api/v1/auth/mfa/resend", "");

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(Integer.parseInt(response.getHeader("Retry-After"))).isBetween(1, 60);
    }

    /** 11 */
    @Test
    void resendReplacesTheToken() throws Exception {
        Browser browser = newBrowser();
        browser.login(createActiveUser().getEmail(), PASSWORD);
        String first = mail.lastToken();
        String second;
        jdbc.update("insert into app_settings (setting_key, setting_value) values (?, '0')",
                "token.mfa.resend.cooldown.seconds");
        try {
            assertThat(browser.post("/api/v1/auth/mfa/resend", "").getStatus()).isEqualTo(202);
            second = mail.lastToken();
        } finally {
            jdbc.update("delete from app_settings where setting_key = ?", "token.mfa.resend.cooldown.seconds");
        }

        assertUnauthorized(browser.sendToken(first));
        assertThat(browser.sendToken(second).getStatus()).isEqualTo(200);
    }

    @Test
    void resendNeedsAPendingSignIn() throws Exception {
        assertUnauthorized(newBrowser().post("/api/v1/auth/mfa/resend", ""));
    }

    /** 12 */
    @Test
    void postWithoutCsrfHeaderIsRefused() throws Exception {
        assertThat(newBrowser().postWithoutCsrf("/api/v1/auth/login", "{}").getStatus()).isEqualTo(403);
    }

    /** 13 */
    @Test
    void cookieIsWorthNothingAfterSignOut() throws Exception {
        User user = createActiveUser();
        Browser browser = signedIn(user);
        Cookie cookie = browser.sessionCookie();

        assertThat(browser.post("/api/v1/auth/logout", "").getStatus()).isEqualTo(204);

        browser.setSessionCookie(cookie);
        assertUnauthorized(browser.get(ME));
        assertThat(countEvents("LOGOUT", user)).isEqualTo(1);
    }

    /** 14 */
    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void secretsAreNeverLogged(CapturedOutput output) throws Exception {
        User user = createActiveUser();
        signedIn(user);
        String token = mail.lastToken();
        newBrowser().login(user.getEmail(), "wrong-secret-password");

        String audit = jdbc.queryForList("select * from audit_events where actor_user_id = ?", user.getId()).toString();
        assertThat(output.getAll() + audit).doesNotContain(token, PASSWORD, "wrong-secret-password");
    }

    @Test
    void sessionEndsAfterTheAbsoluteTimeout() throws Exception {
        User user = createActiveUser();
        jdbc.update("insert into app_settings (setting_key, setting_value) values ('session.absolute-timeout.hours', '0')");
        Browser browser;
        try {
            browser = signedIn(user);
        } finally {
            jdbc.update("delete from app_settings where setting_key = 'session.absolute-timeout.hours'");
        }

        assertUnauthorized(browser.get(ME));
    }

    @Test
    void sessionIsLimitedToThirtyMinutesWithoutActivity() throws Exception {
        User user = createActiveUser();
        signedIn(user);

        Long seconds = jdbc.queryForObject(
                "select max_inactive_interval from spring_session where principal_name = ?", Long.class, user.getEmail());
        assertThat(seconds).isEqualTo(Duration.ofMinutes(30).toSeconds());
    }

    @Test
    void mailFailureRevokesTheToken() throws Exception {
        User user = createActiveUser();
        mail.goDown();

        assertThat(newBrowser().login(user.getEmail(), PASSWORD).getStatus()).isEqualTo(503);

        assertThat(countLiveTokens(user)).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "not json",
            "{\"email\": \"not-an-email\", \"password\": \"x\"}",
            "{\"email\": \"a@supplychain.example\", \"password\": \"x\", \"role\": \"ADMIN\"}"})
    void invalidBodyIsRefused(String body) throws Exception {
        MockHttpServletResponse response = newBrowser().post("/api/v1/auth/login", body);

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentAsString()).contains("The request is not valid.");
    }
}
