package supplychain.server.auth;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import supplychain.server.support.ApiTest;
import supplychain.server.support.Browser;
import supplychain.server.user.domain.User;

import static org.assertj.core.api.Assertions.assertThat;

/** EF-AUTH-08 */
class ChangePasswordTests extends ApiTest {

    private static final String NEW_PASSWORD = "a new long passphrase";

    @Test
    void newPasswordReplacesTheOldOne() throws Exception {
        User user = createActiveUser();
        Browser browser = signedIn(user);
        Browser other = signedIn(user);

        assertThat(change(browser, PASSWORD, NEW_PASSWORD).getStatus()).isEqualTo(204);

        assertThat(browser.get("/api/v1/auth/me").getStatus()).isEqualTo(200);
        assertUnauthorized(other.get("/api/v1/auth/me"));
        assertUnauthorized(newBrowser().login(user.getEmail(), PASSWORD));
        assertThat(newBrowser().login(user.getEmail(), NEW_PASSWORD).getStatus()).isEqualTo(202);
        assertThat(countEvents("PASSWORD_CHANGED", user)).isEqualTo(1);
    }

    @Test
    void wrongCurrentPasswordIsRefusedAndRecorded() throws Exception {
        User user = createActiveUser();
        Browser browser = signedIn(user);

        MockHttpServletResponse response = change(browser, "wrong", NEW_PASSWORD);

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentAsString()).contains("The current password is wrong.");
        assertThat(jdbc.queryForObject(
                "select outcome from audit_events where action = 'PASSWORD_CHANGED' and actor_user_id = ?",
                String.class, user.getId())).isEqualTo("FAILURE");
        assertThat(newBrowser().login(user.getEmail(), PASSWORD).getStatus()).isEqualTo(202);
    }

    @Test
    void attemptsAreLimited() throws Exception {
        Browser browser = signedIn(createActiveUser());
        for (int i = 0; i < 5; i++) {
            assertThat(change(browser, "wrong", NEW_PASSWORD).getStatus()).isEqualTo(400);
        }

        MockHttpServletResponse response = change(browser, PASSWORD, NEW_PASSWORD);

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("900");
    }

    @Test
    void weakPasswordIsRefused() throws Exception {
        assertThat(change(signedIn(createActiveUser()), PASSWORD, "Password1234").getContentAsString())
                .contains("too common");
    }

    @Test
    void needsASession() throws Exception {
        assertUnauthorized(change(newBrowser(), PASSWORD, NEW_PASSWORD));
    }

    private MockHttpServletResponse change(Browser browser, String current, String chosen) throws Exception {
        return browser.post("/api/v1/auth/password", """
                {"currentPassword": "%s", "newPassword": "%s"}""".formatted(current, chosen));
    }
}
