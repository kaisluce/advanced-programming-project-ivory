package supplychain.server.alert.domain;

/** Allowed values of alerts.alert_type */
public enum AlertType {
    LOW_STOCK,
    STOCK_OUT,
    NEAR_EXPIRY,
    EXPIRED,
    DELAY,
    DELIVERY_CHANGED,
    QUALITY_ISSUE,
    RECALL,
    SECURITY,
    TEMPERATURE
}
