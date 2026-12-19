package payments;

import static payments.PaymentContainers.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisabledIfSystemProperty(named = "runKafka", matches = "false")
class KafkaPaymentIT {
    @Test
    void readsPaymentFromBroker() throws Exception {
        // Отдельный брокер на тест позволяет использовать штатное имя топика.
        try (var broker = kafka()) {
            broker.start();
            String address = broker.getBootstrapServers();
            createTopic(address);

            try (var producer = producer(address); var consumer = consumer(address)) {
                var mail = mock(PaymentService.Mailer.class);
                var service = new PaymentService(new KafkaPaymentPublisher(producer), mail);
                service.accept("PAY.7,Анна,2.5", "anna@example.test");

                // Новая группа начинает чтение после публикации, с начала топика.
                consumer.subscribe(List.of("payments"));
                var event = readEvent(consumer);
                assertAll(
                        () -> assertEquals("payments", event.topic()),
                        () -> assertEquals("PAY.7", event.key()),
                        () -> assertEquals("2.50", event.value()));
                verify(mail).send("anna@example.test", "PAY.7 2.50");
            }
        }
    }
}
