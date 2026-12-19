package payments;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import payments.PaymentService.*;

class PaymentServiceTest {
    private final KafkaPublisher kafka = mock(KafkaPublisher.class);
    private final Mailer mail = mock(Mailer.class);
    private PaymentService service;
    private static final String LINE = "PAY.7,Анна,2.5";
    private static final String TO = "anna@example.test";

    @BeforeEach
    void setUp() {
        service = new PaymentService(kafka, mail);
    }

    @Test
    void publishesBeforeSendingReceipt() {
        service.accept(LINE, TO);
        var order = inOrder(kafka, mail);
        order.verify(kafka).publish("payments", "PAY.7", "2.50");
        order.verify(mail).send(TO, "PAY.7 2.50");
        verifyNoMoreInteractions(kafka, mail);
    }

    @Test
    void invalidInputHasNoSideEffects() {
        assertThrows(IllegalArgumentException.class, () -> service.accept("", TO));
        verifyNoInteractions(kafka, mail);
    }

    @Test
    void skipsMailWhenPublishFails() {
        var failure = new IllegalStateException("Kafka unavailable");
        doThrow(failure).when(kafka).publish("payments", "PAY.7", "2.50");
        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> service.accept(LINE, TO)));
        verifyNoInteractions(mail);
    }
}
