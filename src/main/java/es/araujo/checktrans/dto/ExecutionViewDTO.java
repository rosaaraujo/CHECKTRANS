package es.araujo.checktrans.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import es.araujo.checktrans.domain.ElementResult;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record ExecutionViewDTO(Long id, String status, LocalDateTime startDateTime, LocalDateTime endDateTime,
                               LocalDateTime updatedAt, ListView checklist, String url, List<InspectionView> inspections) {

    public record ListView(Long id, String code, String name, Integer version,
                           @JsonInclude(JsonInclude.Include.NON_NULL) String color,
                           @JsonInclude(JsonInclude.Include.NON_NULL) String icon) {
    }

    public record InspectionView(String code, String name, String status, String inspector, LocalDateTime date,
                                 String observations, List<HeaderView> headers, List<ItemView> items,
                                 List<ElementView> elements,
                                 @JsonInclude(JsonInclude.Include.NON_NULL) String color,
                                 @JsonInclude(JsonInclude.Include.NON_NULL) String icon) {
    }

    public record HeaderView(String code, String label, String type, boolean required, String value) {
    }

    public record ItemView(String code, String description, String type, boolean required, String value,
                           String observations) {
    }

    public record ElementView(String name, Integer quantity, List<Map<String, String>> units) {
    }

    public static ExecutionViewDTO from(ChecklistExecutionDTO execution) {
        return new ExecutionViewDTO(execution.getId(), execution.getStatus().name(), execution.getStartDateTime(),
                execution.getEndDateTime(), execution.getUpdatedAt(),
                new ListView(execution.getChecklistId(), execution.getChecklistCode(), execution.getChecklistName(),
                        execution.getVersionNumber(), execution.getColor(), execution.getIcon()),
                "/executions/" + execution.getId(),
                execution.getPhases().stream()
                        .map(phase -> inspection(phase, execution.getCurrentInspectionId()))
                        .toList());
    }

    private static InspectionView inspection(ChecklistExecutionPhaseDTO phase, Long currentId) {
        String status = phase.getCompletedAt() != null ? "COMPLETED"
                : Objects.equals(phase.getId(), currentId) ? "CURRENT" : "PENDING";
        return new InspectionView(phase.getCode(), phase.getName(), status, phase.getInspectorName(),
                phase.getInspectionDate(), phase.getObservations(),
                phase.getHeaders().stream()
                        .map(h -> new HeaderView(h.getHeaderCode(), h.getHeaderLabel(), h.getHeaderType(),
                                Boolean.TRUE.equals(h.getRequired()), h.getValue()))
                        .toList(),
                phase.getItems().stream()
                        .map(i -> new ItemView(i.getCode(), i.getDescription(), i.getItemType(),
                                Boolean.TRUE.equals(i.getRequired()), answer(i), i.getObservations()))
                        .toList(),
                phase.getElements().stream()
                        .map(ExecutionViewDTO::element)
                        .toList(),
                phase.getColor(), phase.getIcon());
    }

    private static String answer(ChecklistExecutionItemDTO item) {
        if ("PHOTO".equals(item.getItemType()) && item.getValue() != null) {
            return "/api/verFoto?id=" + item.getValue();
        }
        return item.getValue();
    }

    private static ElementView element(ElementResult element) {
        List<Map<String, String>> units = new ArrayList<>();
        for (int unit = 0; element.quantity() != null && unit < element.quantity(); unit++) {
            Map<String, String> values = new LinkedHashMap<>();
            for (int c = 0; c < element.characteristics().size(); c++) {
                values.put(element.characteristics().get(c).name(), element.value(unit, c));
            }
            units.add(values);
        }
        return new ElementView(element.name(), element.quantity(), units);
    }
}
