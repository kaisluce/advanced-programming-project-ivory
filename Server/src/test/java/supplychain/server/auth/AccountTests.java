package supplychain.server.auth;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import supplychain.server.support.ApiTest;
import supplychain.server.support.Browser;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;

import java.sql.Timestamp;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** Activation of an account and reset of a password (EF-AUTH-04, EF-AUTH-05). */
class AccountTests extends ApiTest {

    private static final String NEW_PASSWORD = "a new long passphrase";
    private static final String ACTIVATE = "/api/v1/auth/activate";
    private static final String RESET = "/api/v1/auth/reset-password";

    @Test
    void newUserActivatesTheAccountThenSignsIn() throws Exception {
        Browser admin = signedIn(createUser(Role.ADMIN, UserStatus.ACTIVE));
        String email = newEmail();

        MockHttpServletResponse created = create(admin, email);

        assertThat(created.getStatus()).isEqualTo(201);
        assertThat(created.getContentAsString()).contains("\"activationEmailSent\":true", "PENDING");
        assertThat(mail.messages().getLast().to()).isEqualTo(email);
        assertThat(mail.messages().getLast().text()).contains("/activate#token=");
        Browser browser = newBrowser();
        assertThat(setPassword(browser, ACTIVATE, mail.lastToken(), NEW_PASSWORD)).isEqualTo(204);
        User user = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getPasswordHash()).startsWith("{bcrypt-sha256}");
        assertThat(countEvents("ACCOUNT_ACTIVATED", user)).isEqualTo(1);
        assertThat(browser.login(email, NEW_PASSWORD).getStatus()).isEqualTo(202);
    }

    @Test
    void accountIsKeptWhenTheActivationEmailFails() throws Exception {
        Browser admin = signedIn(createUser(Role.ADMIN, UserStatus.ACTIVE));
        String email = newEmail();
        mail.goDown();

        MockHttpServletResponse created = create(admin, email);

        assertThat(created.getStatus()).isEqualTo(201);
        assertThat(created.getContentAsString()).contains("\"activationEmailSent\":false");
        mail.reset();
        Long id = userRepository.findByEmailIgnoreCase(email).orElseThrow().getId();
        assertThat(admin.post("/api/users/" + id + "/activation-link", "").getStatus()).isEqualTo(204);
        assertThat(setPassword(newBrowser(), ACTIVATE, mail.lastToken(), NEW_PASSWORD)).isEqualTo(204);
    }

    @Test
    void activationLinkWorksOnlyOnce() throws Exception {
        String token = activationToken(createUser(Role.PHARMACIST, UserStatus.PENDING));

        assertThat(setPassword(newBrowser(), ACTIVATE, token, NEW_PASSWORD)).isEqualTo(204);
        assertThat(setPassword(newBrowser(), ACTIVATE, token, "another passphrase")).isEqualTo(401);
    }

    @Test
    void expiredActivationLinkIsRefused() throws Exception {
        User user = createUser(Role.PHARMACIST, UserStatus.PENDING);
        String token = activationToken(user);
        jdbc.update("update account_tokens set expires_at = ? where user_id = ?",
                Timestamp.from(Instant.now().minusSeconds(1)), user.getId());

        assertThat(setPassword(newBrowser(), ACTIVATE, token, NEW_PASSWORD)).isEqualTo(401);
    }

    @Test
    void weakPasswordIsRefusedAndTheLinkStillWorks() throws Exception {
        String token = activationToken(createUser(Role.PHARMACIST, UserStatus.PENDING));

        MockHttpServletResponse response = newBrowser().post(ACTIVATE, body(token, "Password1234"));

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentAsString()).contains("too common");
        assertThat(setPassword(newBrowser(), ACTIVATE, token, NEW_PASSWORD)).isEqualTo(204);
    }

    @Test
    void resetInvalidatesThePasswordAndTheSessions() throws Exception {
        User user = createActiveUser();
        Browser browser = signedIn(user);
        User adminUser = createUser(Role.ADMIN, UserStatus.ACTIVE);
        Browser admin = signedIn(adminUser);

        assertThat(admin.post("/api/users/" + user.getId() + "/password-reset", "").getStatus()).isEqualTo(204);

        String token = mail.lastToken();
        assertUnauthorized(browser.get("/api/v1/auth/me"));
        assertUnauthorized(newBrowser().login(user.getEmail(), PASSWORD));
        assertThat(setPassword(newBrowser(), RESET, token, NEW_PASSWORD)).isEqualTo(204);
        assertThat(newBrowser().login(user.getEmail(), NEW_PASSWORD).getStatus()).isEqualTo(202);
        assertUnauthorized(newBrowser().login(user.getEmail(), PASSWORD));
        assertThat(countEvents("PASSWORD_RESET_REQUESTED", adminUser)).isEqualTo(1);
        assertThat(countEvents("PASSWORD_CHANGED", user)).isEqualTo(1);
    }

    @Test
    void resetIsRefusedForAnInactiveAccount() throws Exception {
        User user = createUser(Role.PHARMACIST, UserStatus.INACTIVE);
        Browser admin = signedIn(createUser(Role.ADMIN, UserStatus.ACTIVE));

        assertThat(admin.post("/api/users/" + user.getId() + "/password-reset", "").getStatus()).isEqualTo(409);
    }

    @Test
    void linkOfOneKindIsRefusedForTheOther() throws Exception {
        String token = activationToken(createUser(Role.PHARMACIST, UserStatus.PENDING));

        assertThat(setPassword(newBrowser(), RESET, token, NEW_PASSWORD)).isEqualTo(401);
    }

    @Test
    void deactivationRevokesTheLinks() throws Exception {
        User user = createUser(Role.PHARMACIST, UserStatus.PENDING);
        activationToken(user);
        Browser admin = signedIn(createUser(Role.ADMIN, UserStatus.ACTIVE));

        admin.post("/api/users/" + user.getId() + "/deactivate", "{\"reason\": \"test\"}");

        assertThat(countLiveTokens(user)).isZero();
    }

    private MockHttpServletResponse create(Browser admin, String email) throws Exception {
        return admin.post("/api/users", """
                {"email": "%s", "firstName": "New", "lastName": "User", "role": "QUALITY_OFFICER"}""".formatted(email));
    }

    private String activationToken(User user) throws Exception {
        Browser admin = signedIn(createUser(Role.ADMIN, UserStatus.ACTIVE));
        assertThat(admin.post("/api/users/" + user.getId() + "/activation-link", "").getStatus()).isEqualTo(204);
        return mail.lastToken();
    }

    private int setPassword(Browser browser, String path, String token, String password) throws Exception {
        return browser.post(path, body(token, password)).getStatus();
    }

    private String body(String token, String password) {
        return """
                {"token": "%s", "password": "%s"}""".formatted(token, password);
    }
}
