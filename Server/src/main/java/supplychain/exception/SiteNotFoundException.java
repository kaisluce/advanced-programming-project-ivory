package supplychain.exception;

public class SiteNotFoundException extends RuntimeException {
    public SiteNotFoundException(Long siteId) {
        super("Site %d not found".formatted(siteId));
    }
}