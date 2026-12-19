package payments;

import jakarta.mail.*;
import jakarta.mail.internet.MimeMessage;
import static payments.PaymentContainers.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisabledIfSystemProperty(named = "runSmtp", matches = "false")
class SmtpPaymentIT {
    @Test
    void receivesReceiptOverSmtp() throws Exception {
        try (var mailpit = mailpit()) {
            mailpit.start();
            var mail = new SmtpMailer(mailpit.getHost(), mailpit.getMappedPort(1025));
            var kafka = mock(PaymentService.KafkaPublisher.class);
            var service = new PaymentService(kafka, mail);

            service.accept("PAY.7,Анна,2.5", "anna@example.test");

            // У каждого теста свой пустой ящик. Читаем оригинал принятого письма.
            MimeMessage received = readLatest(mailpit);
            assertAll(
                    () -> assertEquals("receipts@example.test", received.getFrom()[0].toString()),
                    () -> assertEquals("anna@example.test",
                            received.getRecipients(Message.RecipientType.TO)[0].toString()),
                    () -> assertEquals("Квитанция об оплате", received.getSubject()),
                    () -> assertEquals("PAY.7 2.50", received.getContent().toString()
                            .replaceFirst("\\r?\\n$", "")));
            verify(kafka).publish("payments", "PAY.7", "2.50");
        }
    }
}
