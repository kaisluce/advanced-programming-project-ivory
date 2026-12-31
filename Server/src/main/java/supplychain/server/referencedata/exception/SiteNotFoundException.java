package supplychain.server.referencedata.exception;

public class SiteNotFoundException extends RuntimeException {
    public SiteNotFoundException(Long siteId) {
        super("Site %d not found".formatted(siteId));
    }
}