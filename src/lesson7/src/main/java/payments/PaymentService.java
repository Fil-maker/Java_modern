package payments;

public class PaymentService {
    public interface KafkaPublisher {
        void publish(String topic, String key, String value);
    }

    public interface Mailer {
        void send(String to, String body);
    }

    private final KafkaPublisher kafka;
    private final Mailer mail;

    public PaymentService(KafkaPublisher kafka, Mailer mail) {
        this.kafka = kafka;
        this.mail = mail;
    }

    public void accept(String line, String email) {
        Payment p = Payment.parse(line);
        String amount = p.amount().toPlainString();
        kafka.publish("payments", p.id(), amount);
        mail.send(email, p.id() + " " + amount);
    }
}
