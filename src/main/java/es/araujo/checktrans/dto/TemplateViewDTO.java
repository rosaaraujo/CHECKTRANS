package es.araujo.checktrans.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TemplateViewDTO(Long id, String code, String name, String description, boolean active,
                              Integer version, LocalDate versionDate, LocalDateTime createdAt,
                              LocalDateTime updatedAt, String color, String icon, String url,
                              ContentViewDTO content) {

    public static TemplateViewDTO summary(ChecklistTemplateDTO template) {
        return detail(template, null);
    }

    public static TemplateViewDTO detail(ChecklistTemplateDTO template, ContentViewDTO content) {
        return new TemplateViewDTO(template.getId(), template.getCode(), template.getName(),
                template.getDescription(), Boolean.TRUE.equals(template.getActive()),
                template.getCurrentVersionNumber(), template.getCurrentVersionDate(), template.getCreatedAt(),
                template.getUpdatedAt(), template.getColor(), template.getIcon(),
                "/templates/" + template.getId(), content);
    }
}
