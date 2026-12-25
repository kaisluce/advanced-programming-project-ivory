package supplychain.server.auth.service;

import jakarta.servlet.http.HttpServletRequest;

import java.net.InetAddress;
import java.net.UnknownHostException;

/** Address of the client. Behind a reverse proxy, server.forward-headers-strategy must be set. */
public final class ClientIp {

    private ClientIp() {
    }

    public static InetAddress of(HttpServletRequest request) {
        try {
            // An IPv6 address may end with a network interface (%en0), which is not part of the address.
            return InetAddress.getByName(request.getRemoteAddr().split("%")[0]);
        } catch (UnknownHostException e) {
            throw new IllegalStateException("The server always gives a numeric address", e);
        }
    }
}
