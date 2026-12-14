package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.Appearance;
import es.araujo.checktrans.domain.CharacteristicDefinition;
import es.araujo.checktrans.domain.ElementDefinition;
import es.araujo.checktrans.domain.enums.ChecklistHeaderType;
import es.araujo.checktrans.domain.enums.ItemType;
import es.araujo.checktrans.dto.CharacteristicDTO;
import es.araujo.checktrans.dto.ChecklistPhaseCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateItemCreateDTO;
import es.araujo.checktrans.dto.EditableContent;
import es.araujo.checktrans.dto.ElementDTO;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.exception.TemplateContentException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

final class ContentRules {

    private static final List<String> TYPES_WITHOUT_OPTIONS = List.of(
            ItemType.YES_NO_NA.name(), ItemType.TEXT.name(), ItemType.NUMBER.name(), ItemType.DATE.name(),
            ItemType.PHOTO.name(), ItemType.GPS.name());

    private static final List<String> CAPTURED_TYPES = List.of(ItemType.PHOTO.name(), ItemType.GPS.name());

    private static final List<String> ITEM_TYPES = List.of(
            ItemType.YES_NO_NA.name(), ItemType.SELECT.name(), ItemType.TEXT.name(), ItemType.NUMBER.name(),
            ItemType.DATE.name());

    private static final List<String> HEADER_TYPES = Arrays.stream(ChecklistHeaderType.values())
            .map(Enum::name)
            .toList();

    private static final String INVALID_TYPE = "Tipo no v\u00e1lido";

    private static final String INVALID_OPTIONS =
            "Escriba al menos dos opciones distintas separadas por guiones, sin dejar ninguna vac\u00eda";

    private ContentRules() {
    }

    static void normalize(EditableContent dto) {
        dto.setColor(cleanText(dto.getColor()));
        dto.setIcon(cleanText(dto.getIcon()));
        for (ChecklistPhaseCreateDTO phase : dto.getPhases()) {
            phase.setColor(cleanText(phase.getColor()));
            phase.setIcon(cleanText(phase.getIcon()));
        }
        for (ChecklistTemplateHeaderCreateDTO header : dto.getHeaders()) {
            boolean select = ChecklistHeaderType.SELECT.name().equals(header.getHeaderType());
            header.setOptions(select ? cleanText(header.getOptions()) : null);
            header.setRequired(Boolean.TRUE.equals(header.getRequired()));
        }
        for (ChecklistPhaseCreateDTO phase : dto.getPhases()) {
            phase.setDescription(cleanText(phase.getDescription()));
            for (ElementDTO element : phase.getElements()) {
                for (CharacteristicDTO characteristic : element.getCharacteristics()) {
                    boolean select = ItemType.SELECT.name().equals(characteristic.getType());
                    String options = select && characteristic.getOptions() != null
                            ? String.join("-", splitOptions(characteristic.getOptions()))
                            : null;
                    characteristic.setOptions(options);
                }
            }
            for (ChecklistTemplateItemCreateDTO item : phase.getItems()) {
                item.setRequired(Boolean.TRUE.equals(item.getRequired()));
                if (TYPES_WITHOUT_OPTIONS.contains(item.getItemType())) {
                    item.setOptions(null);
                } else if (ItemType.SELECT.name().equals(item.getItemType()) && item.getOptions() != null) {
                    item.setOptions(splitOptions(item.getOptions()).stream().collect(Collectors.joining("-")));
                } else {
                    item.setOptions(cleanText(item.getOptions()));
                }
            }
        }
    }

    static String cleanText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.replace("\r\n", "\n");
    }

    private static List<String> splitOptions(String options) {
        return Arrays.stream(options.split("-", -1))
                .map(String::trim)
                .toList();
    }

    static void validate(EditableContent dto) {
        Map<String, String> errors = new LinkedHashMap<>();
        Set<String> headerCodes = new HashSet<>();
        for (int h = 0; h < dto.getHeaders().size(); h++) {
            ChecklistTemplateHeaderCreateDTO header = dto.getHeaders().get(h);
            if (!headerCodes.add(header.getCode())) {
                errors.put("headers[" + h + "].code",
                        new DuplicateCodeException("Header", header.getCode()).getMessage());
            }
            if (!HEADER_TYPES.contains(header.getHeaderType())) {
                errors.put("headers[" + h + "].headerType", INVALID_TYPE);
            } else if (ChecklistHeaderType.SELECT.name().equals(header.getHeaderType())
                    && header.getOptions() == null) {
                errors.put("headers[" + h + "].options", "Escriba al menos una opci\u00f3n");
            }
        }

        validateAppearance(errors, "", dto.getColor(), dto.getIcon());

        Set<String> phaseCodes = new HashSet<>();
        for (int p = 0; p < dto.getPhases().size(); p++) {
            ChecklistPhaseCreateDTO phase = dto.getPhases().get(p);
            if (!phaseCodes.add(phase.getCode())) {
                errors.put("phases[" + p + "].code",
                        new DuplicateCodeException("Phase", phase.getCode()).getMessage());
            }
            validateAppearance(errors, "phases[" + p + "].", phase.getColor(), phase.getIcon());
            Set<String> itemCodes = new HashSet<>();
            for (int i = 0; i < phase.getItems().size(); i++) {
                ChecklistTemplateItemCreateDTO item = phase.getItems().get(i);
                String prefix = "phases[" + p + "].items[" + i + "].";
                if (!itemCodes.add(item.getCode())) {
                    errors.put(prefix + "code", new DuplicateCodeException("Item", item.getCode()).getMessage());
                }
                if (!ITEM_TYPES.contains(item.getItemType()) && !CAPTURED_TYPES.contains(item.getItemType())) {
                    errors.put(prefix + "itemType", INVALID_TYPE);
                }
                if (ItemType.SELECT.name().equals(item.getItemType()) && !hasValidOptions(item.getOptions())) {
                    errors.put(prefix + "options", INVALID_OPTIONS);
                }
            }
            validateElements(phase, "phases[" + p + "].elements[", errors);
        }
        if (!errors.isEmpty()) {
            throw new TemplateContentException(errors);
        }
    }

    private static void validateElements(ChecklistPhaseCreateDTO phase, String prefix, Map<String, String> errors) {
        Set<String> names = new HashSet<>();
        for (int e = 0; e < phase.getElements().size(); e++) {
            ElementDTO element = phase.getElements().get(e);
            String field = prefix + e + "].";
            if (!names.add(element.getName())) {
                errors.put(field + "name", "Ya existe un elemento con ese nombre en la fase");
            } else if (element.getCharacteristics().isEmpty()) {
                errors.put(field + "name", "A\u00f1ada al menos una caracter\u00edstica");
            }
            Set<String> characteristicNames = new HashSet<>();
            for (int c = 0; c < element.getCharacteristics().size(); c++) {
                CharacteristicDTO characteristic = element.getCharacteristics().get(c);
                String inner = field + "characteristics[" + c + "].";
                if (!characteristicNames.add(characteristic.getName())) {
                    errors.put(inner + "name", "Ya existe una caracter\u00edstica con ese nombre en el elemento");
                }
                if (ItemType.SELECT.name().equals(characteristic.getType())
                        && !hasValidOptions(characteristic.getOptions())) {
                    errors.put(inner + "options", INVALID_OPTIONS);
                }
            }
        }
    }

    static List<ElementDefinition> toDefinitions(List<ElementDTO> elements) {
        return new ArrayList<>(elements.stream()
                .map(element -> new ElementDefinition(element.getName(), element.getCharacteristics().stream()
                        .map(c -> new CharacteristicDefinition(c.getName(), c.getType(), c.getOptions(),
                                c.isRequired()))
                        .toList()))
                .toList());
    }

    static List<ElementDTO> toElementDTOs(List<ElementDefinition> definitions) {
        return new ArrayList<>(definitions.stream()
                .map(definition -> {
                    ElementDTO element = new ElementDTO();
                    element.setName(definition.name());
                    definition.characteristics().forEach(c -> {
                        CharacteristicDTO characteristic = new CharacteristicDTO();
                        characteristic.setName(c.name());
                        characteristic.setType(c.type());
                        characteristic.setOptions(c.options());
                        characteristic.setRequired(c.required());
                        element.getCharacteristics().add(characteristic);
                    });
                    return element;
                })
                .toList());
    }

    private static boolean hasValidOptions(String options) {
        if (options == null) {
            return false;
        }
        List<String> values = splitOptions(options);
        return values.size() >= 2
                && values.stream().noneMatch(String::isEmpty)
                && new HashSet<>(values).size() == values.size();
    }

    private static void validateAppearance(Map<String, String> errors, String prefix, String color, String icon) {
        if (color != null && !Appearance.isColor(color)) {
            errors.put(prefix + "color", "Color no v\u00e1lido");
        }
        if (icon != null && !Appearance.isIcon(icon)) {
            errors.put(prefix + "icon", "Icono no v\u00e1lido");
        }
    }

    static List<Object> signature(EditableContent dto) {
        List<Object> signature = new ArrayList<>();
        signature.add(Arrays.asList("appearance", dto.getColor(), dto.getIcon()));
        for (ChecklistTemplateHeaderCreateDTO header : dto.getHeaders()) {
            signature.add(Arrays.asList("header", header.getCode(), header.getLabel(), header.getHeaderType(),
                    header.getOptions(), header.getRequired()));
        }
        for (ChecklistPhaseCreateDTO phase : dto.getPhases()) {
            signature.add(Arrays.asList("phase", phase.getCode(), phase.getName(), phase.getDescription(),
                    phase.getColor(), phase.getIcon()));
            signature.add(toDefinitions(phase.getElements()));
            for (ChecklistTemplateItemCreateDTO item : phase.getItems()) {
                signature.add(Arrays.asList("item", item.getCode(), item.getDescription(), item.getItemType(),
                        item.getOptions(), item.getRequired()));
            }
        }
        return signature;
    }
}
