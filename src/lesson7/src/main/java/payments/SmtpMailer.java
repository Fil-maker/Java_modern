package payments;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.util.Properties;
import static java.nio.charset.StandardCharsets.UTF_8;

// Учебный SMTP-сервер в контейнере принимает письма без TLS и авторизации.
public record SmtpMailer(String host, int port) implements PaymentService.Mailer {
    @Override
    public void send(String to, String body) {
        var config = new Properties();
        config.setProperty("mail.smtp.host", host);
        config.setProperty("mail.smtp.port", Integer.toString(port));
        config.setProperty("mail.smtp.connectiontimeout", "5000");
        config.setProperty("mail.smtp.timeout", "5000");
        config.setProperty("mail.smtp.writetimeout", "5000");

        try {
            var message = new MimeMessage(Session.getInstance(config));
            message.setFrom(new InternetAddress("receipts@example.test"));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(to, true));
            message.setSubject("Квитанция об оплате", UTF_8.name());
            message.setText(body, UTF_8.name());
            Transport.send(message);
        } catch (MessagingException e) {
            throw new IllegalStateException("SMTP delivery failed", e);
        }
    }
}
