package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.enums.ChecklistHeaderType;
import es.araujo.checktrans.domain.enums.ItemType;
import es.araujo.checktrans.dto.ChecklistPhaseCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateItemCreateDTO;
import es.araujo.checktrans.dto.EditableContent;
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
            ItemType.YES_NO_NA.name(), ItemType.TEXT.name(), ItemType.NUMBER.name(), ItemType.DATE.name());

    private ContentRules() {
    }

    static void normalize(EditableContent dto) {
        for (ChecklistTemplateHeaderCreateDTO header : dto.getHeaders()) {
            boolean select = ChecklistHeaderType.SELECT.name().equals(header.getHeaderType());
            header.setOptions(select ? cleanText(header.getOptions()) : null);
        }
        for (ChecklistPhaseCreateDTO phase : dto.getPhases()) {
            phase.setDescription(cleanText(phase.getDescription()));
            for (ChecklistTemplateItemCreateDTO item : phase.getItems()) {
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
        }

        Set<String> phaseCodes = new HashSet<>();
        for (int p = 0; p < dto.getPhases().size(); p++) {
            ChecklistPhaseCreateDTO phase = dto.getPhases().get(p);
            if (!phaseCodes.add(phase.getCode())) {
                errors.put("phases[" + p + "].code",
                        new DuplicateCodeException("Phase", phase.getCode()).getMessage());
            }
            Set<String> itemCodes = new HashSet<>();
            for (int i = 0; i < phase.getItems().size(); i++) {
                ChecklistTemplateItemCreateDTO item = phase.getItems().get(i);
                String prefix = "phases[" + p + "].items[" + i + "].";
                if (!itemCodes.add(item.getCode())) {
                    errors.put(prefix + "code", new DuplicateCodeException("Item", item.getCode()).getMessage());
                }
                if (ItemType.SELECT.name().equals(item.getItemType()) && !hasValidOptions(item.getOptions())) {
                    errors.put(prefix + "options",
                            "Escriba al menos dos opciones distintas separadas por guiones, sin dejar ninguna vac\u00eda");
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new TemplateContentException(errors);
        }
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

    static List<Object> signature(EditableContent dto) {
        List<Object> signature = new ArrayList<>();
        for (ChecklistTemplateHeaderCreateDTO header : dto.getHeaders()) {
            signature.add(Arrays.asList("header", header.getCode(), header.getLabel(), header.getHeaderType(),
                    header.getOptions(), header.getRequired()));
        }
        for (ChecklistPhaseCreateDTO phase : dto.getPhases()) {
            signature.add(Arrays.asList("phase", phase.getCode(), phase.getName(), phase.getDescription()));
            for (ChecklistTemplateItemCreateDTO item : phase.getItems()) {
                signature.add(Arrays.asList("item", item.getCode(), item.getDescription(), item.getItemType(),
                        item.getOptions(), item.getRequired()));
            }
        }
        return signature;
    }
}
