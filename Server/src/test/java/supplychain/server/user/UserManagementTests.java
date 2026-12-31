package supplychain.server.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletResponse;
import supplychain.server.support.ApiTest;
import supplychain.server.support.Browser;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;

import static org.assertj.core.api.Assertions.assertThat;

/** UC2: rules and audit of the user management (EF-USR-02 to 06, RG-ACC-04). */
class UserManagementTests extends ApiTest {

    private static final String DEACTIVATION = "{\"reason\": \"left the company\"}";

    private User adminUser;
    private Browser admin;

    @BeforeEach
    void signInAsAdministrator() throws Exception {
        adminUser = createUser(Role.ADMIN, UserStatus.ACTIVE);
        admin = signedIn(adminUser);
    }

    @Test
    void creationIsAudited() throws Exception {
        String email = newEmail();

        assertThat(admin.post("/api/users", body(email, "QUALITY_OFFICER")).getStatus()).isEqualTo(201);

        Long id = userRepository.findByEmailIgnoreCase(email).orElseThrow().getId();
        assertThat(lastDetails("USER_CREATED", id)).contains(email, "QUALITY_OFFICER");
        assertThat(countEvents("USER_CREATED", adminUser)).isEqualTo(1);
    }

    @Test
    void emailOfAnotherAccountIsRefusedOnCreation() throws Exception {
        User existing = createUser(Role.PHARMACIST, UserStatus.INACTIVE);

        MockHttpServletResponse response =
                admin.post("/api/users", body(existing.getEmail().toUpperCase(), "QUALITY_OFFICER"));

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(response.getContentAsString()).contains(
                "\"field\":\"email\"", "\"existingUserId\":" + existing.getId(), "\"existingStatus\":\"INACTIVE\"");
    }

    @Test
    void emailOfAnotherAccountIsRefusedOnUpdate() throws Exception {
        User user = createActiveUser();

        assertThat(update(user, createActiveUser().getEmail(), "PHARMACIST").getStatus()).isEqualTo(409);
        assertThat(update(user, user.getEmail().toUpperCase(), "PHARMACIST").getStatus()).isEqualTo(200);
    }

    @Test
    void updateIsAuditedWithOldAndNewValues() throws Exception {
        User user = createActiveUser();

        assertThat(update(user, user.getEmail(), "QUALITY_OFFICER").getStatus()).isEqualTo(200);

        assertThat(lastDetails("USER_MODIFIED", user.getId()))
                .contains("role", "PHARMACIST", "QUALITY_OFFICER")
                .doesNotContain("email");
        assertThat(lastDetails("ROLE_CHANGED", user.getId())).contains("PHARMACIST", "QUALITY_OFFICER");
    }

    @Test
    void updateWithoutChangeIsNotAudited() throws Exception {
        User user = createActiveUser();

        assertThat(update(user, user.getEmail(), "PHARMACIST").getStatus()).isEqualTo(200);

        assertThat(countEvents("USER_MODIFIED", adminUser)).isZero();
    }

    @Test
    void deactivationThenReactivationAreAudited() throws Exception {
        User user = createActiveUser();

        assertThat(deactivate(user, DEACTIVATION).getStatus()).isEqualTo(200);
        assertThat(deactivate(user, DEACTIVATION).getStatus()).isEqualTo(409);
        assertThat(admin.post(path(user) + "/reactivate", "").getStatus()).isEqualTo(200);

        assertThat(lastDetails("USER_DEACTIVATED", user.getId())).contains("left the company");
        assertThat(countEvents("USER_DEACTIVATED", adminUser)).isEqualTo(1);
        assertThat(countEvents("USER_REACTIVATED", adminUser)).isEqualTo(1);
    }

    @Test
    void deactivationNeedsAReason() throws Exception {
        User user = createActiveUser();

        MockHttpServletResponse response = deactivate(user, "{\"reason\": \"  \"}");

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentAsString()).contains("must not be blank");

        assertThat(statusOf(user)).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void pendingAccountCannotSkipItsActivation() throws Exception {
        User user = createUser(Role.PHARMACIST, UserStatus.PENDING);

        assertThat(admin.post(path(user) + "/reactivate", "").getStatus()).isEqualTo(409);

        assertThat(statusOf(user)).isEqualTo(UserStatus.PENDING);
    }

    @Test
    void administratorCannotDeactivateTheirOwnAccount() throws Exception {
        assertThat(deactivate(adminUser, DEACTIVATION).getStatus()).isEqualTo(409);

        assertThat(statusOf(adminUser)).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void administratorCannotChangeTheirOwnRole() throws Exception {
        assertThat(update(adminUser, adminUser.getEmail(), "QUALITY_OFFICER").getStatus()).isEqualTo(403);

        assertThat(userRepository.findById(adminUser.getId()).orElseThrow().getRole()).isEqualTo(Role.ADMIN);
        assertThat(countEvents("ACCESS_DENIED", adminUser)).isEqualTo(1);
    }

    /** The acting administrator is deactivated in the database, as if by a request at the same moment. */
    @Test
    void lastActiveAdministratorIsProtected() throws Exception {
        User last = createUser(Role.ADMIN, UserStatus.ACTIVE);
        jdbc.update("update users set status = 'INACTIVE' where role = 'ADMIN' and id <> ?", last.getId());

        MockHttpServletResponse deactivated = deactivate(last, DEACTIVATION);
        MockHttpServletResponse demoted = update(last, last.getEmail(), "QUALITY_OFFICER");

        assertThat(deactivated.getStatus()).isEqualTo(409);
        assertThat(deactivated.getContentAsString()).contains("last active administrator");
        assertThat(demoted.getStatus()).isEqualTo(409);
        assertThat(statusOf(last)).isEqualTo(UserStatus.ACTIVE);
    }

    private MockHttpServletResponse update(User user, String email, String role) throws Exception {
        return update(user, email, role, userRepository.findById(user.getId()).orElseThrow().getVersion());
    }

    private MockHttpServletResponse update(User user, String email, String role, Long version) throws Exception {
        String siteId = role.equals("PHARMACIST") ? "1" : "null";
        return admin.put(path(user), """
                {"email": "%s", "firstName": "Test", "lastName": "User", "role": "%s", "siteId": %s, "version": %d}"""
                .formatted(email, role, siteId, version));
    }

    private MockHttpServletResponse deactivate(User user, String body) throws Exception {
        return admin.post(path(user) + "/deactivate", body);
    }

    /** EF-USR-08: both administrators read the same version, then save one after the other. */
    @Test
    void secondOfTwoConcurrentUpdatesIsRefused() throws Exception {
        User user = createActiveUser();
        String firstEmail = newEmail();

        assertThat(update(user, firstEmail, "PHARMACIST", 0L).getStatus()).isEqualTo(200);
        MockHttpServletResponse second = update(user, newEmail(), "PHARMACIST", 0L);

        assertThat(second.getStatus()).isEqualTo(409);
        assertThat(second.getContentAsString()).contains("Reload");
        assertThat(userRepository.findById(user.getId()).orElseThrow().getEmail()).isEqualTo(firstEmail);
        assertThat(countEvents("USER_MODIFIED", adminUser)).isEqualTo(1);
    }

    @Test
    void signInDoesNotCauseAFalseConflict() throws Exception {
        User user = createActiveUser();
        signedIn(user);

        assertThat(update(user, user.getEmail(), "QUALITY_OFFICER", 0L).getStatus()).isEqualTo(200);
    }

    /** Each line: the field expected in the answer, then the change made to a valid body. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
            email      | "email": null
            email      | "email": "not-an-email"
            firstName  | "firstName": "  "
            lastName   | "lastName": null
            lastName   | "lastName": "a\\nb"
            phone      | "phone": "0123456789012345678901234567890"
            role       | "role": null
            siteId     | "role": "PHARMACIST"
            regionId   | "role": "REGIONAL_PLANNER"
            supplierId | "role": "PARTNER"
            siteId     | "siteId": 1
            """)
    void invalidFieldIsRefusedAndNamed(String field, String change) throws Exception {
        String email = newEmail();
        String valid = body(email, "QUALITY_OFFICER");
        // The last value wins when a key is repeated.
        MockHttpServletResponse response =
                admin.post("/api/users", valid.substring(0, valid.length() - 1) + ", " + change + "}");

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentAsString())
                .contains("The request is not valid.", "\"field\":\"" + field + "\"");
        assertThat(userRepository.findByEmailIgnoreCase(email)).isEmpty();
    }

    @Test
    void updateNeedsTheVersionAndAValidAttachment() throws Exception {
        User user = createActiveUser();

        assertThat(admin.put(path(user), body(user.getEmail(), "QUALITY_OFFICER")).getContentAsString())
                .contains("\"field\":\"version\"");
        assertThat(admin.put(path(user), """
                {"email": "%s", "firstName": "Test", "lastName": "User", "role": "PARTNER", "version": 0}"""
                .formatted(user.getEmail())).getContentAsString()).contains("\"field\":\"supplierId\"");
    }

    private UserStatus statusOf(User user) {
        return userRepository.findById(user.getId()).orElseThrow().getStatus();
    }

    private String path(User user) {
        return "/api/users/" + user.getId();
    }

    private String body(String email, String role) {
        return """
                {"email": "%s", "firstName": "Test", "lastName": "User", "role": "%s"}""".formatted(email, role);
    }
}
