package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.CharacteristicDefinition;
import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.ChecklistExecutionHeader;
import es.araujo.checktrans.domain.ChecklistExecutionItem;
import es.araujo.checktrans.domain.ChecklistExecutionPhase;
import es.araujo.checktrans.domain.ElementResult;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.domain.enums.ItemType;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ExecutionSaveDTO;
import es.araujo.checktrans.dto.InspectionCompleteDTO;
import es.araujo.checktrans.dto.InspectionPatchDTO;
import es.araujo.checktrans.dto.InspectionPatchDTO.ElementPatch;
import es.araujo.checktrans.dto.InspectionPatchDTO.ItemPatch;
import es.araujo.checktrans.dto.InspectionPatchDTO.LocationPatch;
import es.araujo.checktrans.exception.ExecutionClosedException;
import es.araujo.checktrans.exception.ExecutionConflictException;
import es.araujo.checktrans.exception.InspectionRejectedException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InspectionApiService {

    private static final Duration DATABASE_PRECISION = Duration.ofNanos(1_000);

    private static final int FIRST_YEAR = 1900;

    private static final int LAST_YEAR = 9999;

    private final ChecklistExecutionRepository executionRepository;

    private final ChecklistExecutionService executionService;

    public InspectionApiService(ChecklistExecutionRepository executionRepository,
                                ChecklistExecutionService executionService) {
        this.executionRepository = executionRepository;
        this.executionService = executionService;
    }

    public ChecklistExecutionDTO save(InspectionPatchDTO patch) {
        ChecklistExecutionPhase inspection = open(patch.getId(), patch.getInspection(), patch.getUpdatedAt());
        Map<ChecklistExecutionItem, ItemPatch> items = match("Item", patch.getItems(), inspection.getItems(),
                ChecklistExecutionItem::getCode);

        ExecutionSaveDTO form = new ExecutionSaveDTO();
        form.setInspectorName(sent(patch.getInspector(), inspection.getInspectorName()));
        form.setInspectionDate(sent(patch.getDate(), inspection.getInspectionDate()));
        form.setObservations(sent(patch.getObservations(), inspection.getObservations()));
        form.setHeaders(headers(patch, inspection));
        form.setItems(answers(items));
        form.setElements(elements(patch, inspection));
        requireStorable(form);
        executionService.saveInspection(patch.getId(), inspection.getId(), form);

        items.forEach((item, change) -> capture(patch.getId(), inspection.getId(), item, change));
        return reload(patch.getId());
    }

    public ChecklistExecutionDTO attachPhoto(Long id, String inspectionCode, String itemCode, byte[] content) {
        ChecklistExecutionPhase inspection = open(id, inspectionCode, null);
        Map<ChecklistExecutionItem, byte[]> item = match("Item", Map.of(itemCode, content), inspection.getItems(),
                ChecklistExecutionItem::getCode);
        executionService.attachPhoto(id, inspection.getId(), item.keySet().iterator().next().getId(), content);
        return reload(id);
    }

    public ChecklistExecutionDTO complete(InspectionCompleteDTO completeDTO) {
        ChecklistExecutionPhase inspection = open(completeDTO.id(), completeDTO.inspection(),
                completeDTO.updatedAt());
        if (inspection.getInspectionDate() == null) {
            inspection.setInspectionDate(LocalDateTime.now());
        }
        executionService.completeInspection(completeDTO.id(), inspection.getId());
        return reload(completeDTO.id());
    }

    private ChecklistExecutionPhase open(Long id, String code, LocalDateTime updatedAt) {
        ChecklistExecution execution = executionRepository.findForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe ninguna ejecuci\u00f3n con el id " + id));
        ChecklistExecutionPhase inspection = execution.getPhases().stream()
                .filter(phase -> phase.getCode().equals(code))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "La ejecuci\u00f3n no tiene ninguna inspecci\u00f3n '" + code + "'"));
        if (execution.getStatus() != ExecutionStatus.IN_PROGRESS) {
            throw new ExecutionClosedException();
        }
        ChecklistExecutionPhase current = execution.getPhases().stream()
                .filter(phase -> !phase.isCompleted())
                .findFirst()
                .orElseThrow(ExecutionClosedException::new);
        if (current != inspection) {
            throw new ExecutionConflictException("La inspecci\u00f3n '" + code
                    + "' no es la que est\u00e1 en curso: ahora es '" + current.getCode() + "'");
        }
        if (updatedAt != null && Duration.between(updatedAt, execution.getUpdatedAt()).abs()
                .compareTo(DATABASE_PRECISION) > 0) {
            throw new ExecutionConflictException("La ejecuci\u00f3n ha cambiado desde que se ley\u00f3");
        }
        return inspection;
    }

    private ChecklistExecutionDTO reload(Long id) {
        executionRepository.flush();
        return executionService.findById(id);
    }

    private static void requireStorable(ExecutionSaveDTO form) {
        LocalDateTime date = form.getInspectionDate();
        if (date != null && (date.getYear() < FIRST_YEAR || date.getYear() > LAST_YEAR)) {
            throw new InspectionRejectedException("Valor no v\u00e1lido en 'date': " + date);
        }
        Stream<String> texts = Stream.of(
                Stream.of(form.getInspectorName(), form.getObservations()),
                form.getHeaders().values().stream(),
                form.getItems().values().stream().flatMap(item -> Stream.of(item.getValue(), item.getObservations())),
                form.getElements().values().stream().flatMap(element -> element.getValues().values().stream())
                        .flatMap(unit -> unit.values().stream()))
                .flatMap(Function.identity());
        if (texts.anyMatch(text -> text != null && text.indexOf('\0') >= 0)) {
            throw new InspectionRejectedException("Hay un texto con caracteres no permitidos");
        }
    }

    private static <T> T sent(Optional<T> value, T current) {
        return value == null ? current : value.orElse(null);
    }

    private static Map<Long, String> headers(InspectionPatchDTO patch, ChecklistExecutionPhase inspection) {
        Map<Long, String> headers = new HashMap<>();
        if (patch.getHeaders() != null) {
            patch.getHeaders().keySet().forEach(code -> headers.put(
                    find("Cabecera", code, inspection.getHeaders(), ChecklistExecutionHeader::getHeaderCode).getId(),
                    patch.getHeaders().get(code)));
        }
        return headers;
    }

    private static Map<Long, ExecutionSaveDTO.ItemForm> answers(Map<ChecklistExecutionItem, ItemPatch> items) {
        Map<Long, ExecutionSaveDTO.ItemForm> forms = new LinkedHashMap<>();
        items.forEach((item, change) -> {
            boolean location = ItemType.GPS.name().equals(item.getItemType());
            if (change.getLocation() != null && !location) {
                throw new InspectionRejectedException("El item '" + item.getCode() + "' no admite una ubicaci\u00f3n");
            }
            if (isCaptured(item) && change.getValue() != null && change.getValue().isPresent()) {
                throw new InspectionRejectedException("El item '" + item.getCode() + "' se rellena con "
                        + (location ? "'location'" : "/api/adjuntarFoto"));
            }
            ExecutionSaveDTO.ItemForm form = new ExecutionSaveDTO.ItemForm();
            form.setValue(sent(change.getValue(), item.getValue()));
            form.setObservations(sent(change.getObservations(), item.getObservations()));
            forms.put(item.getId(), form);
        });
        return forms;
    }

    private void capture(Long id, Long inspectionId, ChecklistExecutionItem item, ItemPatch change) {
        if (change.getLocation() != null && change.getLocation().isPresent()) {
            LocationPatch location = change.getLocation().get();
            if (location.latitude() == null || location.longitude() == null || location.accuracy() == null) {
                throw new InspectionRejectedException("La ubicaci\u00f3n de '" + item.getCode()
                        + "' necesita 'latitude', 'longitude' y 'accuracy'");
            }
            executionService.saveLocation(id, inspectionId, item.getId(), location.latitude(), location.longitude(),
                    location.accuracy());
        } else if (isCaptured(item) && (change.getLocation() != null || change.getValue() != null)) {
            if (ItemType.GPS.name().equals(item.getItemType())) {
                executionService.removeLocation(id, inspectionId, item.getId());
            } else {
                executionService.removePhoto(id, inspectionId, item.getId());
            }
        }
    }

    private static boolean isCaptured(ChecklistExecutionItem item) {
        return ItemType.GPS.name().equals(item.getItemType()) || ItemType.PHOTO.name().equals(item.getItemType());
    }

    private static Map<Integer, ExecutionSaveDTO.ElementForm> elements(InspectionPatchDTO patch,
                                                                       ChecklistExecutionPhase inspection) {
        Map<Integer, ExecutionSaveDTO.ElementForm> forms = new HashMap<>();
        match("Elemento", patch.getElements(), inspection.getElements(), ElementResult::name)
                .forEach((element, change) -> forms.put(indexOf(element, inspection.getElements()),
                        elementForm(element, change)));
        return forms;
    }

    private static int indexOf(ElementResult element, List<ElementResult> elements) {
        return IntStream.range(0, elements.size())
                .filter(index -> elements.get(index) == element)
                .findFirst()
                .orElseThrow();
    }

    private static ExecutionSaveDTO.ElementForm elementForm(ElementResult element, ElementPatch change) {
        String quantity = sent(change.getQuantity(), element.quantity() == null ? null : element.quantity().toString());
        List<Map<String, String>> units = change.getUnits() == null ? List.of() : change.getUnits();
        if (!units.isEmpty() && (quantity == null
                || quantity.trim().matches("\\d{1,3}") && units.size() > Integer.parseInt(quantity.trim()))) {
            throw new InspectionRejectedException("'" + element.name()
                    + "' tiene m\u00e1s unidades en 'units' que las indicadas en 'quantity'");
        }
        Map<Integer, Map<Integer, String>> values = new HashMap<>();
        for (int unit = 0; unit < units.size(); unit++) {
            Map<Integer, String> unitValues = new HashMap<>();
            if (units.get(unit) != null) {
                units.get(unit).forEach((name, value) -> unitValues.put(
                        element.characteristics().indexOf(find("Caracter\u00edstica", name, element.characteristics(),
                                CharacteristicDefinition::name)), value));
            }
            values.put(unit, unitValues);
        }
        ExecutionSaveDTO.ElementForm form = new ExecutionSaveDTO.ElementForm();
        form.setQuantity(quantity);
        form.setValues(values);
        return form;
    }

    private static <T, C> Map<T, C> match(String kind, Map<String, C> changes, List<T> all, Function<T, String> code) {
        Map<T, C> matched = new LinkedHashMap<>();
        if (changes != null) {
            changes.forEach((key, change) -> {
                if (change == null) {
                    throw new InspectionRejectedException(kind + " '" + key + "' sin datos");
                }
                matched.put(find(kind, key, all, code), change);
            });
        }
        return matched;
    }

    private static <T> T find(String kind, String key, List<T> all, Function<T, String> code) {
        List<T> found = all.stream().filter(candidate -> key.equals(code.apply(candidate))).toList();
        if (found.size() != 1) {
            throw new InspectionRejectedException(found.isEmpty()
                    ? kind + " desconocido o ajeno a esta inspecci\u00f3n: " + key
                    : kind + " repetido en la lista, no se puede distinguir: " + key);
        }
        return found.get(0);
    }
}
