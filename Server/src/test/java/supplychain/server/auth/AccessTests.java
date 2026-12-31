package supplychain.server.auth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.mock.web.MockHttpServletResponse;
import supplychain.server.support.ApiTest;
import supplychain.server.support.Browser;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;

import static org.assertj.core.api.Assertions.assertThat;

/** Who may call what, and what happens to the sessions when an account changes. */
class AccessTests extends ApiTest {

    @Test
    void everythingIsClosedWithoutASession() throws Exception {
        assertUnauthorized(newBrowser().get("/api/users"));
        assertUnauthorized(newBrowser().get("/api/v1/a-path-without-any-rule"));
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void onlyAdministratorsManageUsers(Role role) throws Exception {
        MockHttpServletResponse response = signedIn(createUser(role, UserStatus.ACTIVE)).get("/api/users");

        assertThat(response.getStatus()).isEqualTo(role == Role.ADMIN ? 200 : 403);
    }

    @Test
    void refusalsAreRecordedAndTheThirdRaisesAnAlert() throws Exception {
        User user = createActiveUser();
        Browser browser = signedIn(user);
        String alert = "SECURITY:ACCESS:" + user.getId();

        browser.get("/api/users");
        browser.get("/api/users/1");
        assertThat(countAlerts(alert)).isZero();
        browser.get("/api/users");

        assertThat(countEvents("ACCESS_DENIED", user)).isEqualTo(3);
        assertThat(countAlerts(alert)).isEqualTo(1);
    }

    @Test
    void missingCsrfHeaderIsNotRecordedAsAForbiddenAction() throws Exception {
        User user = createActiveUser();

        assertThat(signedIn(user).postWithoutCsrf("/api/v1/auth/logout", "").getStatus()).isEqualTo(403);

        assertThat(countEvents("ACCESS_DENIED", user)).isZero();
    }

    /** Scenario 15 of ADR 0001. */
    @Test
    void deactivationEndsTheSessions() throws Exception {
        User user = createActiveUser();
        Browser browser = signedIn(user);
        Browser admin = signedIn(createUser(Role.ADMIN, UserStatus.ACTIVE));

        assertThat(admin.post("/api/users/" + user.getId() + "/deactivate", "{\"reason\": \"test\"}").getStatus())
                .isEqualTo(200);

        assertUnauthorized(browser.get("/api/v1/auth/me"));
    }

    @Test
    void changeOfRoleEndsTheSessions() throws Exception {
        User user = createActiveUser();
        Browser browser = signedIn(user);
        Browser admin = signedIn(createUser(Role.ADMIN, UserStatus.ACTIVE));

        assertThat(admin.put("/api/users/" + user.getId(), """
                {"email": "%s", "firstName": "Test", "lastName": "User", "role": "QUALITY_OFFICER", "version": 0}"""
                .formatted(user.getEmail())).getStatus()).isEqualTo(200);

        assertUnauthorized(browser.get("/api/v1/auth/me"));
    }
}
