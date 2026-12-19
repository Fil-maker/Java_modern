package lesson8;

import java.math.BigDecimal;
import java.util.List;
import payments.Payment;

/** Старт практикума: найдите две утечки изменяемого состояния. */
public record PaymentReport(List<Payment> payments, int[] rejectedLines) {
    public BigDecimal total() {
        return payments.stream()
                .map(Payment::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
