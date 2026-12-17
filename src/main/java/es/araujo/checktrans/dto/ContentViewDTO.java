package es.araujo.checktrans.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ContentViewDTO(String code, String name, String description, String color, String icon,
                             List<HeaderView> headers, List<PhaseView> phases) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record HeaderView(String code, String label, String headerType, String options, boolean required) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PhaseView(String code, String name, String description, String color, String icon,
                            List<ItemView> items, List<ElementView> elements) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ItemView(String code, String description, String itemType, String options, boolean required) {
    }

    public record ElementView(String name, List<CharacteristicView> characteristics) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CharacteristicView(String name, String type, String options, boolean required) {
    }

    public static ContentViewDTO from(ChecklistTemplateCreateDTO content) {
        return from(content.getCode(), content.getName(), content.getDescription(), content);
    }

    public static ContentViewDTO from(ChecklistEditDTO content) {
        return from(content.getCode(), content.getName(), null, content);
    }

    private static ContentViewDTO from(String code, String name, String description, EditableContent content) {
        return new ContentViewDTO(code, name, description, content.getColor(), content.getIcon(),
                content.getHeaders().stream()
                        .map(h -> new HeaderView(h.getCode(), h.getLabel(), h.getHeaderType(), h.getOptions(),
                                Boolean.TRUE.equals(h.getRequired())))
                        .toList(),
                content.getPhases().stream().map(ContentViewDTO::phase).toList());
    }

    private static PhaseView phase(ChecklistPhaseCreateDTO phase) {
        return new PhaseView(phase.getCode(), phase.getName(), phase.getDescription(), phase.getColor(),
                phase.getIcon(),
                phase.getItems().stream()
                        .map(i -> new ItemView(i.getCode(), i.getDescription(), i.getItemType(), i.getOptions(),
                                Boolean.TRUE.equals(i.getRequired())))
                        .toList(),
                phase.getElements().stream()
                        .map(e -> new ElementView(e.getName(), e.getCharacteristics().stream()
                                .map(c -> new CharacteristicView(c.getName(), c.getType(), c.getOptions(),
                                        c.isRequired()))
                                .toList()))
                        .toList());
    }
}
