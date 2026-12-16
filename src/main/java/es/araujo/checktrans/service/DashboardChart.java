package es.araujo.checktrans.service;

import es.araujo.checktrans.dto.DashboardDTO;
import es.araujo.checktrans.dto.DashboardExecutionRowDTO;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class DashboardChart {

    private static final int MAX_LABELS = 8;

    private static final int TICKS = 4;

    private DashboardChart() {
    }

    static DashboardDTO.Chart create(LocalDate from, LocalDate to, List<DashboardExecutionRowDTO> executions) {
        Unit unit = Unit.of(ChronoUnit.DAYS.between(from, to) + 1);
        if (executions.isEmpty()) {
            return new DashboardDTO.Chart(unit.description, List.of(), ticks(0));
        }
        LocalDate first = unit == Unit.YEAR ? executions.get(0).start().toLocalDate() : from;
        LocalDate last = unit == Unit.YEAR ? executions.get(executions.size() - 1).start().toLocalDate() : to;
        Map<LocalDate, long[]> counts = new HashMap<>();
        for (DashboardExecutionRowDTO execution : executions) {
            counts.computeIfAbsent(unit.start(execution.start().toLocalDate()), date -> new long[2])
                    [execution.failures() > 0 ? 1 : 0]++;
        }
        List<LocalDate> starts = new ArrayList<>();
        for (LocalDate date = unit.start(first); !date.isAfter(last); date = unit.next(date)) {
            starts.add(date);
        }
        int every = (starts.size() + MAX_LABELS - 1) / MAX_LABELS;
        List<DashboardDTO.Bucket> buckets = new ArrayList<>();
        long most = 0;
        for (LocalDate start : starts) {
            long[] count = counts.getOrDefault(start, new long[2]);
            most = Math.max(most, count[0] + count[1]);
            buckets.add(new DashboardDTO.Bucket(start.format(unit.label), unit.prefix + start.format(unit.fullLabel),
                    buckets.size() % every == 0, count[0], count[1]));
        }
        return new DashboardDTO.Chart(unit.description, buckets, ticks(most));
    }

    private static List<Integer> ticks(long most) {
        int needed = (int) Math.max(1, (most + TICKS - 1) / TICKS);
        int step = 1;
        for (int scale = 1; step < needed; scale *= 10) {
            for (int factor : new int[] {1, 2, 5, 10}) {
                step = scale * factor;
                if (step >= needed) {
                    break;
                }
            }
        }
        List<Integer> ticks = new ArrayList<>();
        for (int i = TICKS; i >= 0; i--) {
            ticks.add(i * step);
        }
        return ticks;
    }

    private enum Unit {
        DAY("por día", "", "dd/MM", "dd/MM/yyyy"),
        WEEK("por semana", "Semana del ", "dd/MM", "dd/MM/yyyy"),
        MONTH("por mes", "", "MMM yy", "MMMM 'de' yyyy"),
        YEAR("por año", "", "yyyy", "yyyy");

        private final String description;

        private final String prefix;

        private final DateTimeFormatter label;

        private final DateTimeFormatter fullLabel;

        Unit(String description, String prefix, String label, String fullLabel) {
            Locale spanish = Locale.forLanguageTag("es");
            this.description = description;
            this.prefix = prefix;
            this.label = DateTimeFormatter.ofPattern(label, spanish);
            this.fullLabel = DateTimeFormatter.ofPattern(fullLabel, spanish);
        }

        private static Unit of(long days) {
            if (days <= 31) {
                return DAY;
            }
            return days <= 184 ? WEEK : days <= 1096 ? MONTH : YEAR;
        }

        private LocalDate start(LocalDate date) {
            return switch (this) {
                case DAY -> date;
                case WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                case MONTH -> date.withDayOfMonth(1);
                case YEAR -> date.withDayOfYear(1);
            };
        }

        private LocalDate next(LocalDate date) {
            return switch (this) {
                case DAY -> date.plusDays(1);
                case WEEK -> date.plusWeeks(1);
                case MONTH -> date.plusMonths(1);
                case YEAR -> date.plusYears(1);
            };
        }
    }
}
