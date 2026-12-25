package supplychain.server.common.notification;

/** Sends a message to a person. The tests replace it with a fake (ADR 0001). */
public interface NotificationPort {

    /** @throws org.springframework.mail.MailException when the message could not be sent */
    void send(String to, String subject, String text);
}
