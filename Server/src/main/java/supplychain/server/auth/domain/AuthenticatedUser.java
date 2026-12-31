package supplychain.server.auth.domain;

import org.springframework.security.core.AuthenticatedPrincipal;
import supplychain.server.user.domain.Role;

import java.io.Serializable;

/** The signed-in user, as kept in the session. */
public record AuthenticatedUser(Long id, String email, Role role) implements AuthenticatedPrincipal, Serializable {

    /** Spring Session stores this name with the session, to find all the sessions of a user. */
    @Override
    public String getName() {
        return email;
    }
}
