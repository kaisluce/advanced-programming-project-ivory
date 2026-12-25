package supplychain.server.auth.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import supplychain.server.alert.service.AlertService;
import supplychain.server.audit.service.AuditService;
import supplychain.server.auth.domain.AuthenticatedUser;
import supplychain.server.common.settings.SettingService;

import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;

/** Records the refused actions, and warns when a user collects them (RG-ACC-03, EF-AUD-06). */
@Service
public class AccessDeniedService {

    private static final int MAX_PATH_LENGTH = 200;

    private final AuditService auditService;
    private final AlertService alertService;
    private final SettingService settings;

    public AccessDeniedService(AuditService auditService, AlertService alertService, SettingService settings) {
        this.auditService = auditService;
        this.alertService = alertService;
        this.settings = settings;
    }

    public void record(AuthenticatedUser user, InetAddress ip, String method, String path) {
        String shortPath = path.length() <= MAX_PATH_LENGTH ? path : path.substring(0, MAX_PATH_LENGTH);
        auditService.recordAccessDenied(user.id(), user.role(), ip, method, shortPath);

        Duration window = Duration.ofMinutes(settings.getInt("security.access-denied.window.minutes", 10));
        long count = auditService.countAccessDenied(user.id(), Instant.now().minus(window));
        if (count < settings.getInt("security.access-denied.count", 3)) {
            return;
        }
        try {
            alertService.raiseSecurity("SECURITY:ACCESS:" + user.id(), "Repeated forbidden actions",
                    "One user tried several actions that are not allowed.", user.id());
        } catch (DataIntegrityViolationException e) {
            // Another request raised the same alert at the same time: once is enough.
        }
    }
}
