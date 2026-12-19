package payments;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.common.serialization.*;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import static org.junit.jupiter.api.Assertions.*;

final class PaymentContainers {
    private PaymentContainers() {}

    static KafkaContainer kafka() {
        return new KafkaContainer("apache/kafka-native:3.9.1");
    }

    static GenericContainer<?> mailpit() {
        return new GenericContainer<>("axllent/mailpit:v1.27.4")
                .withExposedPorts(1025, 8025)
                .withEnv("MP_SMTP_DISABLE_RDNS", "true")
                .waitingFor(Wait.forHttp("/readyz").forPort(8025));
    }

    static void createTopic(String address) throws Exception {
        try (Admin admin = Admin.create(Map.of("bootstrap.servers", address))) {
            var topic = new NewTopic("payments", 1, (short) 1);
            admin.createTopics(List.of(topic)).all().get(30, TimeUnit.SECONDS);
        }
    }

    static KafkaProducer<String, String> producer(String address) {
        return new KafkaProducer<>(
                Map.of("bootstrap.servers", address, "acks", "all", "max.block.ms", 15000),
                new StringSerializer(), new StringSerializer());
    }

    static KafkaConsumer<String, String> consumer(String address) {
        return new KafkaConsumer<>(
                Map.of("bootstrap.servers", address, "group.id", UUID.randomUUID().toString(),
                        "auto.offset.reset", "earliest", "enable.auto.commit", false),
                new StringDeserializer(), new StringDeserializer());
    }

    static ConsumerRecord<String, String> readEvent(KafkaConsumer<String, String> consumer) {
        long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        while (System.nanoTime() < deadline) {
            var records = consumer.poll(Duration.ofMillis(500));
            if (!records.isEmpty()) return records.iterator().next();
        }
        return fail("No event in payments within 30 seconds");
    }

    static MimeMessage readLatest(GenericContainer<?> mailpit) throws Exception {
        var uri = new URI("http", null, mailpit.getHost(), mailpit.getMappedPort(8025),
                "/api/v1/message/latest/raw", null, null);
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5)).GET().build();
        try (var client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            assertEquals(200, response.statusCode(), "Mailpit did not return the receipt");
            return new MimeMessage(Session.getInstance(new Properties()),
                    new ByteArrayInputStream(response.body()));
        }
    }
}
