package es.araujo.checktrans.dto;

import es.araujo.checktrans.domain.enums.ExecutionStatus;
import java.time.LocalDateTime;

public record DashboardExecutionRowDTO(Long id, Long checklistId, String code, String name, LocalDateTime start,
                                       ExecutionStatus status, Long failures) {
}
