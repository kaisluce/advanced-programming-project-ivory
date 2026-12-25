package supplychain.server.support;

import org.springframework.mail.MailSendException;
import supplychain.server.common.notification.NotificationPort;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Keeps the messages instead of sending them (ADR 0001). */
public class FakeNotificationPort implements NotificationPort {

    private static final Pattern TOKEN = Pattern.compile("#token=(\\S+)");

    public record Message(String to, String subject, String text) {
    }

    private final List<Message> messages = new ArrayList<>();
    private boolean down;

    @Override
    public void send(String to, String subject, String text) {
        if (down) {
            throw new MailSendException("fake mail service down");
        }
        messages.add(new Message(to, subject, text));
    }

    public void reset() {
        messages.clear();
        down = false;
    }

    public void goDown() {
        down = true;
    }

    public List<Message> messages() {
        return messages;
    }

    public String lastToken() {
        Matcher matcher = TOKEN.matcher(messages.getLast().text());
        if (!matcher.find()) {
            throw new AssertionError("No token in the last message");
        }
        return matcher.group(1);
    }
}
