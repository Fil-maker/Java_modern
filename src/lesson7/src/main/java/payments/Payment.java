package payments;

import java.math.BigDecimal;

public record Payment(String id, String name, BigDecimal amount) {
    // Упрощённый формат урока 6. Запятые внутри полей не поддерживаются.
    public static Payment parse(String line) {
        String[] parts = line.split(",", -1);
        if (parts.length != 3 || !parts[0].matches("PAY\\.[0-9]+")
                || parts[1].isBlank() || !parts[2].matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Invalid payment");
        }
        return new Payment(parts[0], parts[1], new BigDecimal(parts[2]).setScale(2));
    }
}
