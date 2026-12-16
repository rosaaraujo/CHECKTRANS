package es.araujo.checktrans.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChecklistViewDTO(Long id, String code, String name, Integer version, int headerCount, int phaseCount,
                               int itemCount, OriginView template, LocalDateTime createdAt,
                               LocalDateTime updatedAt, String color, String icon, String url,
                               ContentViewDTO content) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record OriginView(Long id, String name, Integer version) {
    }

    public static ChecklistViewDTO summary(ChecklistDTO checklist) {
        return detail(checklist, null);
    }

    public static ChecklistViewDTO detail(ChecklistDTO checklist, ContentViewDTO content) {
        OriginView origin = checklist.getTemplateId() == null ? null
                : new OriginView(checklist.getTemplateId(), checklist.getTemplateName(),
                        checklist.getTemplateVersionNumber());
        return new ChecklistViewDTO(checklist.getId(), checklist.getCode(), checklist.getName(),
                checklist.getVersionNumber(), checklist.getHeaderCount(), checklist.getPhaseCount(),
                checklist.getItemCount(), origin, checklist.getCreatedAt(), checklist.getUpdatedAt(),
                checklist.getColor(), checklist.getIcon(), "/checklists/" + checklist.getId(), content);
    }
}
