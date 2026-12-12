package es.araujo.checktrans.domain.enums;

import java.util.List;

public enum ChecklistStatus {
    DRAFT,
    COMPLETED,
    APPROVED,
    REJECTED;

    public List<ChecklistStatus> nextStatuses() {
        return switch (this) {
            case DRAFT -> List.of(COMPLETED);
            case COMPLETED -> List.of(APPROVED, REJECTED);
            case APPROVED, REJECTED -> List.of();
        };
    }
}
