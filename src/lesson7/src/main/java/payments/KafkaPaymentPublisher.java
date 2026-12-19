package payments;

import java.util.concurrent.*;
import org.apache.kafka.clients.producer.*;

public record KafkaPaymentPublisher(Producer<String, String> producer)
        implements PaymentService.KafkaPublisher {
    @Override
    public void publish(String topic, String key, String value) {
        var record = new ProducerRecord<>(topic, key, value);
        try {
            // Сервис отправляет квитанцию только после подтверждения брокера.
            producer.send(record).get(15, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Kafka publish interrupted", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Kafka publish failed", e);
        }
    }
}
