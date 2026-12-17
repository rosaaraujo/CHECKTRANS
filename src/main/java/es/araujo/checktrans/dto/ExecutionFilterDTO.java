package es.araujo.checktrans.dto;

import es.araujo.checktrans.domain.enums.ExecutionStatus;
import java.time.LocalDate;

public record ExecutionFilterDTO(
        String text,
        String inspector,
        ExecutionStatus status,
        LocalDate from,
        LocalDate to,
        Long checklistId) {

    public ExecutionFilterDTO(String text, String inspector, ExecutionStatus status, LocalDate from, LocalDate to) {
        this(text, inspector, status, from, to, null);
    }

    public boolean isActive() {
        return hasText(text) || hasText(inspector) || status != null || from != null || to != null
                || checklistId != null;
    }

    public boolean isDateRangeInverted() {
        return from != null && to != null && from.isAfter(to);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
