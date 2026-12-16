package es.araujo.checktrans.dto;

import es.araujo.checktrans.repository.SearchText;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record ExecutionSummaryDTO(Long id, String status, LocalDateTime startDateTime, LocalDateTime endDateTime,
                                  LocalDateTime updatedAt, ListView checklist, Map<String, String> headers,
                                  List<String> inspectors, long completedInspections, int totalInspections,
                                  boolean advancedPdf, String url) {

    public record ListView(Long id, String code, String name, Integer version) {
    }

    public static ExecutionSummaryDTO from(ChecklistExecutionDTO execution, boolean advancedPdf) {
        Map<String, String> headers = new LinkedHashMap<>();
        execution.getPhases().stream()
                .flatMap(phase -> phase.getHeaders().stream())
                .forEach(header -> headers.put(header.getHeaderCode(), header.getValue()));
        Map<String, String> inspectors = new LinkedHashMap<>();
        execution.getPhases().stream()
                .map(ChecklistExecutionPhaseDTO::getInspectorName)
                .filter(Objects::nonNull)
                .filter(name -> !name.isBlank())
                .forEach(name -> inspectors.putIfAbsent(SearchText.pattern(name), name.trim()));
        return new ExecutionSummaryDTO(execution.getId(), execution.getStatus().name(),
                execution.getStartDateTime(), execution.getEndDateTime(), execution.getUpdatedAt(),
                new ListView(execution.getChecklistId(), execution.getChecklistCode(), execution.getChecklistName(),
                        execution.getVersionNumber()),
                headers, List.copyOf(inspectors.values()),
                execution.getPhases().stream().filter(phase -> phase.getCompletedAt() != null).count(),
                execution.getPhases().size(), advancedPdf, "/executions/" + execution.getId());
    }
}
