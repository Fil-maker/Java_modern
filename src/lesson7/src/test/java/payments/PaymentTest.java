package payments;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {
    @Test
    void keepsLeadingZeros() {
        String line = "PAY.007,Анна,2.50";
        Payment p = Payment.parse(line);
        assertAll(
                () -> assertEquals("PAY.007", p.id()),
                () -> assertEquals("Анна", p.name()),
                () -> assertEquals(new BigDecimal("2.50"), p.amount()));
    }

    @ParameterizedTest
    @CsvSource({"0,0.00", "2.5,2.50", "2.51,2.51"})
    void formatsAmount(String raw, String expected) {
        Payment p = Payment.parse("PAY.7,Анна," + raw);
        assertEquals(expected, p.amount().toPlainString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "PAYx7,Анна,1", "PAY.7, ,1", "PAY.7,Аня,",
            "PAY.7,Аня,-1", "PAY.7,Аня,1.001", "PAY.7,Аня,1,2"})
    void rejectsInvalidLine(String line) {
        assertThrows(IllegalArgumentException.class, () -> Payment.parse(line));
    }
}
