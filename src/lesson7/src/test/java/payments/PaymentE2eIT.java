package payments;

import static payments.PaymentContainers.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;
import static org.junit.jupiter.api.Assertions.*;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;

@DisabledIfSystemProperty(named = "runE2e", matches = "false")
class PaymentE2eIT {
    @Test
    void keepsEventWhenSmtpGoesDownAfterPublish() throws Exception {
        try (var broker = kafka(); var inbox = mailpit()) {
            broker.start();
            inbox.start();
            String address = broker.getBootstrapServers();
            createTopic(address);

            try (var producer = producer(address); var consumer = consumer(address)) {
                var mail = new SmtpMailer(inbox.getHost(), inbox.getMappedPort(1025));
                var kafka = new KafkaPaymentPublisher(producer);
                // Декоратор останавливает Mailpit строго после подтверждения Kafka.
                PaymentService.KafkaPublisher publishThenStopMail = (topic, key, value) -> {
                    kafka.publish(topic, key, value);
                    inbox.stop();
                };
                var service = new PaymentService(publishThenStopMail, mail);

                var error = assertThrows(IllegalStateException.class,
                        () -> service.accept("PAY.008,Анна,4.5", "anna@example.test"));
                assertEquals("SMTP delivery failed", error.getMessage());
                assertInstanceOf(MessagingException.class, error.getCause());
                assertFalse(inbox.isRunning());

                // После ошибки читаем топик независимым клиентом.
                consumer.subscribe(List.of("payments"));
                var event = readEvent(consumer);
                assertAll(
                        () -> assertEquals("payments", event.topic()),
                        () -> assertEquals("PAY.008", event.key()),
                        () -> assertEquals("4.50", event.value()));
            }
        }
    }

    @Test
    void publishesPaymentAndSendsMatchingReceipt() throws Exception {
        // Отдельный брокер на тест позволяет использовать штатное имя топика.
        try (var broker = kafka(); var inbox = mailpit()) {
            broker.start();
            inbox.start();
            String address = broker.getBootstrapServers();
            createTopic(address);

            try (var producer = producer(address); var consumer = consumer(address)) {
                var mail = new SmtpMailer(inbox.getHost(), inbox.getMappedPort(1025));
                var service = new PaymentService(new KafkaPaymentPublisher(producer), mail);
                service.accept("PAY.007,Анна,2.5", "anna@example.test");

                // Новая группа начинает чтение после публикации, с начала топика.
                consumer.subscribe(List.of("payments"));
                var event = readEvent(consumer);
                var receipt = readLatest(inbox);
                String body = receipt.getContent().toString().replaceFirst("\\r?\\n$", "");

                assertAll(
                        () -> assertEquals("payments", event.topic()),
                        () -> assertEquals("PAY.007", event.key()),
                        () -> assertEquals("2.50", event.value()),
                        () -> assertEquals("receipts@example.test", receipt.getFrom()[0].toString()),
                        () -> assertEquals("anna@example.test",
                                receipt.getRecipients(Message.RecipientType.TO)[0].toString()),
                        () -> assertEquals("Квитанция об оплате", receipt.getSubject()),
                        () -> assertEquals("PAY.007 2.50", body),
                        () -> assertEquals(event.key() + " " + event.value(), body));
            }
        }
    }
}
