package lesson8;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import payments.Payment;

public class ReportWorkshop {
    public static void main(String[] args) throws Exception {
        var accepted = new ArrayList<Payment>();
        var rejected = new ArrayList<Integer>();
        int lineNumber = 0;
        for (String line : Files.readAllLines(Path.of("src/lesson6/payments.csv"), StandardCharsets.UTF_8)) {
            lineNumber++;
            try {
                accepted.add(Payment.parse(line));
            } catch (IllegalArgumentException ex) {
                rejected.add(lineNumber);
            }
        }
        int[] errors = rejected.stream().mapToInt(Integer::intValue).toArray();
        PaymentReport report = new PaymentReport(accepted, errors);
        System.out.println("Initial total: " + report.total());
        accepted.clear();
        errors[0] = 99;
        System.out.println("After source changes: " + report.total() + " " + Arrays.toString(report.rejectedLines()));
        try {
            report.payments().clear();
            System.out.println("List: writable");
        } catch (UnsupportedOperationException ex) {
            System.out.println("List: protected");
        }
        report.rejectedLines()[1] = 77;
        System.out.println("After accessor change: " + Arrays.toString(report.rejectedLines()));
    }
}
