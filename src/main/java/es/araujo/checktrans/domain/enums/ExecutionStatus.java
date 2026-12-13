package es.araujo.checktrans.domain.enums;

import java.util.List;

public enum ExecutionStatus {
    IN_PROGRESS,
    COMPLETED,
    APPROVED,
    REJECTED;

    public List<ExecutionStatus> nextStatuses() {
        return this == COMPLETED ? List.of(APPROVED, REJECTED) : List.of();
    }
}
