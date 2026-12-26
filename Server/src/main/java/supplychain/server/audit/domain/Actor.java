package supplychain.server.audit.domain;

import supplychain.server.user.domain.Role;

import java.net.InetAddress;

/** Who does an action, and from which address. */
public record Actor(Long id, Role role, InetAddress ip) {
}
