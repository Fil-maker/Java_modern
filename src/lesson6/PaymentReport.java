package lesson6;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ввод: одна запись на строку, например PAY.42,Анна Иванова,2.50
 * Вывод: идентификатор, имя и сумма каждой принятой записи, затем общий итог.
 * Ошибочные строки пропускаются с сообщением в stderr.
 */
public class PaymentReport {
    private static final Pattern ID = Pattern.compile("PAY\\.([0-9]+)");
    private static final Pattern AMOUNT = Pattern.compile("[0-9]+(?:\\.[0-9]{1,2})?");

    public static void main(String[] args) {
        Scanner input = new Scanner(System.in, StandardCharsets.UTF_8);
        printReport(input, System.out, System.err);
    }

    private static void printReport(Scanner input, PrintStream output, PrintStream errors) {
        int lineNumber = 0;
        BigDecimal total = BigDecimal.ZERO;
        while (input.hasNextLine()) {
            String[] fields = input.nextLine().split(",", -1);
            lineNumber++;
            if (fields.length != 3) {
                errors.printf("Line %d: expected three fields%n", lineNumber);
                continue;
            }

            Matcher id = ID.matcher(fields[0]);
            String name = fields[1];
            String amountText = fields[2];
            if (!id.matches() || name.isBlank() || !AMOUNT.matcher(amountText).matches()) {
                errors.printf("Line %d: invalid payment%n", lineNumber);
                continue;
            }

            BigDecimal amount = new BigDecimal(amountText);
            total = total.add(amount);
            output.printf(Locale.ROOT, "%s,%s,%.2f%n", id.group(1), name, amount);
        }
        output.printf(Locale.ROOT, "TOTAL,,%.2f%n", total);
    }
}
