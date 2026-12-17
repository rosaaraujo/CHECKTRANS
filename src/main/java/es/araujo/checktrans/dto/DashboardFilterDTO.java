package es.araujo.checktrans.dto;

import java.time.LocalDate;

public record DashboardFilterDTO(LocalDate from, LocalDate to, Long checklistId, String inspector) {

    private static final int DEFAULT_DAYS = 30;

    public static DashboardFilterDTO of(LocalDate from, LocalDate to, Long checklistId, String inspector) {
        LocalDate end = to != null ? to : from != null && from.isAfter(LocalDate.now()) ? from : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_DAYS - 1L);
        return new DashboardFilterDTO(start, end, checklistId,
                inspector == null || inspector.isBlank() ? null : inspector.trim());
    }

    public boolean isDateRangeInverted() {
        return from.isAfter(to);
    }
}
