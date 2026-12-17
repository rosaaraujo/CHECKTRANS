package es.araujo.checktrans.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record AnswerTotalsDTO(long yes, long no, long na) {

    public static final AnswerTotalsDTO NONE = new AnswerTotalsDTO(0, 0, 0);

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private static final BigDecimal STEP = new BigDecimal("0.1");

    public AnswerTotalsDTO plus(String answer, long total) {
        return switch (answer) {
            case "SI" -> new AnswerTotalsDTO(yes + total, no, na);
            case "NO" -> new AnswerTotalsDTO(yes, no + total, na);
            default -> new AnswerTotalsDTO(yes, no, na + total);
        };
    }

    public long answered() {
        return yes + no;
    }

    public String conformity() {
        return percentage(yes, answered());
    }

    public static String percentage(long part, long total) {
        if (total == 0) {
            return "-";
        }
        BigDecimal value = BigDecimal.valueOf(part).multiply(HUNDRED)
                .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
        if (part < total && value.compareTo(HUNDRED) == 0) {
            value = HUNDRED.subtract(STEP);
        }
        if (part > 0 && value.signum() == 0) {
            value = STEP;
        }
        return value.stripTrailingZeros().toPlainString().replace('.', ',') + "\u00a0%";
    }
}
