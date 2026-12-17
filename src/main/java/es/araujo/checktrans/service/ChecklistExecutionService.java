package es.araujo.checktrans.service;

import es.araujo.checktrans.audit.AuthorNames;
import es.araujo.checktrans.audit.CurrentAuthor;
import es.araujo.checktrans.domain.CharacteristicDefinition;
import es.araujo.checktrans.domain.ElementResult;
import es.araujo.checktrans.domain.Checklist;
import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.ChecklistExecutionHeader;
import es.araujo.checktrans.domain.ChecklistExecutionItem;
import es.araujo.checktrans.domain.ChecklistExecutionPhase;
import es.araujo.checktrans.domain.ChecklistExecutionPhoto;
import es.araujo.checktrans.domain.ChecklistHeaderValue;
import es.araujo.checktrans.domain.ChecklistItem;
import es.araujo.checktrans.domain.ChecklistListPhase;
import es.araujo.checktrans.domain.ChecklistVersion;
import es.araujo.checktrans.domain.enums.ChecklistHeaderType;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.domain.enums.ItemType;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ChecklistExecutionHeaderDTO;
import es.araujo.checktrans.dto.ChecklistExecutionItemDTO;
import es.araujo.checktrans.dto.ChecklistExecutionPhaseDTO;
import es.araujo.checktrans.dto.ChecklistOptionDTO;
import es.araujo.checktrans.dto.ExecutionFilterDTO;
import es.araujo.checktrans.dto.ExecutionSaveDTO;
import es.araujo.checktrans.dto.ExecutionCreateDTO;
import es.araujo.checktrans.exception.ExecutionClosedException;
import es.araujo.checktrans.exception.InspectionRejectedException;
import es.araujo.checktrans.exception.InvalidStatusTransitionException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.repository.ChecklistExecutionPhotoRepository;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.repository.SearchText;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ChecklistExecutionService {

    private static final LocalDateTime FIRST_DATE = LocalDateTime.of(1900, 1, 1, 0, 0);

    private static final LocalDateTime LAST_DATE = LocalDateTime.of(9999, 12, 31, 0, 0);

    private static final Logger log = LoggerFactory.getLogger(ChecklistExecutionService.class);

    private static final int MAX_INSPECTOR_NAME = 100;
    private static final int MAX_QUANTITY = 100;
    private static final int MAX_ACCURACY = 10_000_000;
    private static final List<String> YES_NO_NA_ANSWERS = List.of("SI", "NO", "NA");

    private final ChecklistExecutionRepository executionRepository;
    private final ChecklistRepository checklistRepository;
    private final AuthorNames authorNames;
    private final CurrentAuthor currentAuthor;
    private final ChecklistExecutionPhotoRepository photoRepository;

    public ChecklistExecutionService(ChecklistExecutionRepository executionRepository,
                                     ChecklistRepository checklistRepository,
                                     AuthorNames authorNames,
                                     CurrentAuthor currentAuthor,
                                     ChecklistExecutionPhotoRepository photoRepository) {
        this.executionRepository = executionRepository;
        this.checklistRepository = checklistRepository;
        this.authorNames = authorNames;
        this.currentAuthor = currentAuthor;
        this.photoRepository = photoRepository;
    }

    @Transactional(readOnly = true)
    public Page<ChecklistExecutionDTO> search(ExecutionFilterDTO filter, Pageable pageable) {
        return searchEntities(filter, pageable).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public List<ChecklistOptionDTO> findLists() {
        return checklistRepository.findOptions();
    }

    @Transactional(readOnly = true)
    public List<Long> findIds(ExecutionFilterDTO filter, int limit) {
        return searchEntities(filter, PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(ChecklistExecution::getId)
                .getContent();
    }

    @Transactional(readOnly = true)
    public List<ChecklistExecutionDTO> findByIds(Collection<Long> ids) {
        return executionRepository.findAllById(ids).stream()
                .sorted(Comparator.comparing(ChecklistExecution::getId))
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Long> findMissing(Collection<Long> ids) {
        Set<Long> found = new HashSet<>(executionRepository.findExistingIds(ids));
        return ids.stream().filter(id -> !found.contains(id)).sorted().toList();
    }

    private Page<ChecklistExecution> searchEntities(ExecutionFilterDTO filter, Pageable pageable) {
        List<ExecutionStatus> statuses = filter.status() != null
                ? List.of(filter.status())
                : List.of(ExecutionStatus.values());
        LocalDateTime from = filter.from() != null ? filter.from().atStartOfDay() : FIRST_DATE;
        LocalDateTime until = filter.to() != null ? filter.to().plusDays(1).atStartOfDay() : LAST_DATE;
        return executionRepository.search(SearchText.pattern(filter.text()), SearchText.pattern(filter.inspector()),
                        statuses, from, until, filter.checklistId() == null ? 0L : filter.checklistId(), pageable);
    }

    @Transactional(readOnly = true)
    public List<ChecklistExecutionDTO> findByChecklist(Long checklistId) {
        return executionRepository.findByChecklistIdOrderByCreatedAtDescIdDesc(checklistId).stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<Long, ChecklistExecutionDTO> findLatestByChecklist(Collection<Long> checklistIds) {
        Map<Long, ChecklistExecutionDTO> latest = new LinkedHashMap<>();
        for (Long checklistId : checklistIds) {
            executionRepository.findTopByChecklistIdOrderByCreatedAtDescIdDesc(checklistId)
                    .ifPresent(execution -> latest.put(checklistId, toDTO(execution)));
        }
        return latest;
    }

    @Transactional(readOnly = true)
    public Map<Long, ChecklistExecutionDTO> findInProgressByChecklist(Collection<Long> checklistIds) {
        Map<Long, ChecklistExecutionDTO> running = new LinkedHashMap<>();
        for (Long checklistId : checklistIds) {
            findInProgress(checklistId)
                    .ifPresent(execution -> running.put(checklistId, toDTO(execution)));
        }
        return running;
    }

    @Transactional(readOnly = true)
    public ChecklistExecutionDTO findById(Long id) {
        ChecklistExecution execution = executionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe ninguna ejecuci\u00f3n con el id " + id));
        return toDTO(execution);
    }

    @Transactional(readOnly = true)
    public Map<String, ChecklistExecutionPhaseDTO> findInspectionsByListPhase(Long id) {
        ChecklistExecution execution = executionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ChecklistExecution", id));
        return byListPhase(execution);
    }

    @Transactional(readOnly = true)
    public Optional<Long> findExample(Long checklistId) {
        return findChecklist(checklistId).getCurrentVersion()
                .flatMap(version -> executionRepository.findTopByVersionIdAndStatusNotOrderByCreatedAtDescIdDesc(
                        version.getId(), ExecutionStatus.IN_PROGRESS))
                .map(ChecklistExecution::getId);
    }

    @Transactional(readOnly = true)
    public BlankExecution blank(Long checklistId) {
        ChecklistExecution execution = newExecution(findChecklist(checklistId));
        return new BlankExecution(toDTO(execution), byListPhase(execution));
    }

    public record BlankExecution(ChecklistExecutionDTO execution, Map<String, ChecklistExecutionPhaseDTO> phases) {
    }

    private Checklist findChecklist(Long checklistId) {
        return checklistRepository.findById(checklistId)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist", checklistId));
    }

    private Map<String, ChecklistExecutionPhaseDTO> byListPhase(ChecklistExecution execution) {
        Map<String, ChecklistExecutionPhaseDTO> phases = new LinkedHashMap<>();
        List<ChecklistListPhase> listPhases = execution.getVersion().getPhases();
        for (ChecklistExecutionPhase phase : execution.getPhases()) {
            int position = phase.getPhaseOrder() - 1;
            if (position >= 0 && position < listPhases.size()) {
                phases.put(listPhases.get(position).getCode(), toPhaseDTO(phase));
            }
        }
        return phases;
    }

    public ChecklistExecutionDTO startExecution(Long checklistId) {
        Checklist checklist = checklistRepository.findById(checklistId)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist", checklistId));

        Optional<ChecklistExecution> inProgress = findInProgress(checklistId);
        if (inProgress.isPresent()) {
            return toDTO(inProgress.get());
        }

        return saveStarted(checklist);
    }

    public ChecklistExecutionDTO startNewExecution(Long checklistId) {
        Checklist checklist = checklistRepository.findById(checklistId)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist", checklistId));
        return saveStarted(checklist);
    }

    private ChecklistExecutionDTO saveStarted(Checklist checklist) {
        ChecklistExecution saved = executionRepository.save(newExecution(checklist));
        log.info("ChecklistExecution started with id: {}", saved.getId());
        return toDTO(saved);
    }

    public ChecklistExecutionDTO createWithHeaders(ExecutionCreateDTO createDTO) {
        Checklist checklist = checklistRepository.findById(createDTO.checklistId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe ninguna lista con el id " + createDTO.checklistId()));
        ChecklistExecution execution = newExecution(checklist);
        ChecklistExecutionPhase first = currentInspection(execution).orElseThrow();
        first.setInspectorName(createDTO.inspector().trim());
        fillHeaders(first, createDTO.headers() != null ? createDTO.headers() : Map.of());

        if (!first.getHeaders().isEmpty()) {
            first.setInspectionDate(LocalDateTime.now());
            requireFilled(first);
            complete(first);
            if (currentInspection(execution).isEmpty()) {
                execution.setStatus(ExecutionStatus.COMPLETED);
                execution.setEndDateTime(LocalDateTime.now());
            }
        }

        ChecklistExecution saved = executionRepository.save(execution);
        log.info("ChecklistExecution created with id: {} for checklist {}", saved.getId(), checklist.getId());
        return toDTO(saved);
    }

    private void complete(ChecklistExecutionPhase inspection) {
        inspection.setCompletedAt(LocalDateTime.now());
        inspection.setCompletedBy(currentAuthor.getCurrentAuditor().orElse(null));
    }

    private ChecklistExecution newExecution(Checklist checklist) {
        ChecklistExecution execution = new ChecklistExecution();
        execution.setChecklist(checklist);
        execution.setStartDateTime(LocalDateTime.now());
        execution.setStatus(ExecutionStatus.IN_PROGRESS);
        checklist.getCurrentVersion().ifPresent(version -> addInspections(execution, version));
        if (execution.getPhases().isEmpty()) {
            throw new InspectionRejectedException("La lista no tiene contenido que inspeccionar");
        }
        return execution;
    }

    private void fillHeaders(ChecklistExecutionPhase inspection, Map<String, String> values) {
        List<String> codes = inspection.getHeaders().stream()
                .map(ChecklistExecutionHeader::getHeaderCode)
                .toList();
        List<String> unknown = values.keySet().stream()
                .filter(code -> !codes.contains(code))
                .toList();
        if (!unknown.isEmpty()) {
            throw new InspectionRejectedException("Cabecera desconocida: " + String.join(", ", unknown));
        }
        inspection.getHeaders().forEach(header ->
                header.setValue(normalizeHeaderValue(header, values.get(header.getHeaderCode()))));
    }

    public ChecklistExecutionDTO saveInspection(Long executionId, Long inspectionId, ExecutionSaveDTO saveDTO) {
        ChecklistExecution execution = findOpenExecution(executionId);
        ChecklistExecutionPhase inspection = requireCurrent(execution, inspectionId);

        String inspectorName = trimToNull(saveDTO.getInspectorName());
        if (inspectorName != null && inspectorName.length() > MAX_INSPECTOR_NAME) {
            throw new InspectionRejectedException("El nombre del inspector no puede tener m\u00e1s de 100 caracteres");
        }
        Map<ChecklistExecutionHeader, String> headerValues = readHeaderValues(inspection, saveDTO.getHeaders());
        Map<ChecklistExecutionItem, ExecutionSaveDTO.ItemForm> itemForms = readItemForms(inspection, saveDTO.getItems());

        List<ElementResult> elements = readElements(inspection, saveDTO.getElements());

        execution.setUpdatedAt(LocalDateTime.now());
        inspection.setInspectorName(inspectorName);
        inspection.setElements(elements);
        inspection.setInspectionDate(saveDTO.getInspectionDate());
        inspection.setObservations(trimToNull(saveDTO.getObservations()));
        headerValues.forEach(ChecklistExecutionHeader::setValue);
        itemForms.forEach((item, form) -> {
            if (!isCaptured(item)) {
                item.setValue(trimToNull(form.getValue()));
            }
            item.setObservations(trimToNull(form.getObservations()));
        });

        ChecklistExecution saved = executionRepository.save(execution);
        log.info("Inspection {} of execution {} saved", inspection.getCode(), executionId);
        return toDTO(saved);
    }

    public Long attachPhoto(Long executionId, Long inspectionId, Long itemId, byte[] content) {
        ChecklistExecution execution = findOpenExecution(executionId);
        ChecklistExecutionItem item = requirePhotoItem(requireCurrent(execution, inspectionId), itemId);
        PhotoValidator.requireJpeg(content);

        photoRepository.deleteByExecutionItemId(itemId);
        ChecklistExecutionPhoto photo = photoRepository.save(new ChecklistExecutionPhoto(itemId, content));
        item.setValue(String.valueOf(photo.getId()));
        execution.setUpdatedAt(LocalDateTime.now());
        executionRepository.save(execution);
        log.info("Photo {} attached to item {} of execution {}", photo.getId(), itemId, executionId);
        return photo.getId();
    }

    public void removePhoto(Long executionId, Long inspectionId, Long itemId) {
        ChecklistExecution execution = findOpenExecution(executionId);
        ChecklistExecutionItem item = requirePhotoItem(requireCurrent(execution, inspectionId), itemId);

        photoRepository.deleteByExecutionItemId(itemId);
        item.setValue(null);
        execution.setUpdatedAt(LocalDateTime.now());
        executionRepository.save(execution);
        log.info("Photo removed from item {} of execution {}", itemId, executionId);
    }

    @Transactional(readOnly = true)
    public byte[] findPhoto(Long photoId) {
        return photoRepository.findById(photoId)
                .map(ChecklistExecutionPhoto::getContent)
                .orElseThrow(() -> new ResourceNotFoundException("No existe ninguna foto con el id " + photoId));
    }

    private ChecklistExecutionItem requirePhotoItem(ChecklistExecutionPhase inspection, Long itemId) {
        return inspection.getItems().stream()
                .filter(item -> item.getId().equals(itemId) && isPhoto(item))
                .findFirst()
                .orElseThrow(() -> new InspectionRejectedException("El item no admite fotos"));
    }

    public String saveLocation(Long executionId, Long inspectionId, Long itemId,
                               double latitude, double longitude, double accuracy) {
        ChecklistExecution execution = findOpenExecution(executionId);
        ChecklistExecutionItem item = requireLocationItem(requireCurrent(execution, inspectionId), itemId);
        if (!(Math.abs(latitude) <= 90) || !(Math.abs(longitude) <= 180)
                || !(accuracy >= 0 && accuracy <= MAX_ACCURACY)) {
            throw new InspectionRejectedException("La ubicaci\u00f3n recibida no es v\u00e1lida");
        }

        String value = String.format(Locale.ROOT, "%.6f,%.6f,%d", latitude, longitude, Math.round(accuracy));
        item.setValue(value);
        execution.setUpdatedAt(LocalDateTime.now());
        executionRepository.save(execution);
        log.info("Location saved for item {} of execution {}", itemId, executionId);
        return value;
    }

    public void removeLocation(Long executionId, Long inspectionId, Long itemId) {
        ChecklistExecution execution = findOpenExecution(executionId);
        ChecklistExecutionItem item = requireLocationItem(requireCurrent(execution, inspectionId), itemId);

        item.setValue(null);
        execution.setUpdatedAt(LocalDateTime.now());
        executionRepository.save(execution);
        log.info("Location removed from item {} of execution {}", itemId, executionId);
    }

    private ChecklistExecutionItem requireLocationItem(ChecklistExecutionPhase inspection, Long itemId) {
        return inspection.getItems().stream()
                .filter(item -> item.getId().equals(itemId) && ItemType.GPS.name().equals(item.getItemType()))
                .findFirst()
                .orElseThrow(() -> new InspectionRejectedException("El item no admite una ubicaci\u00f3n"));
    }

    private boolean isCaptured(ChecklistExecutionItem item) {
        return isPhoto(item) || ItemType.GPS.name().equals(item.getItemType());
    }

    private boolean isPhoto(ChecklistExecutionItem item) {
        return ItemType.PHOTO.name().equals(item.getItemType());
    }

    public ChecklistExecutionDTO completeInspection(Long executionId, Long inspectionId) {
        ChecklistExecution execution = findOpenExecution(executionId);
        ChecklistExecutionPhase inspection = requireCurrent(execution, inspectionId);
        requireFilled(inspection);

        complete(inspection);
        execution.setUpdatedAt(LocalDateTime.now());
        if (currentInspection(execution).isEmpty()) {
            execution.setStatus(ExecutionStatus.COMPLETED);
            execution.setEndDateTime(LocalDateTime.now());
        }

        ChecklistExecution saved = executionRepository.save(execution);
        log.info("Inspection {} of execution {} completed", inspection.getCode(), executionId);
        return toDTO(saved);
    }

    public ChecklistExecutionDTO reopen(Long executionId) {
        ChecklistExecution execution = findExecution(executionId);
        if (!isReopenable(execution)) {
            throw new InspectionRejectedException("Una ejecuci\u00f3n aprobada o rechazada no se puede reabrir");
        }
        ChecklistExecutionPhase last = lastCompletedInspection(execution)
                .orElseThrow(() -> new InspectionRejectedException("No hay ninguna inspecci\u00f3n completada"));
        last.setCompletedAt(null);
        last.setCompletedBy(null);
        execution.setUpdatedAt(LocalDateTime.now());
        execution.setStatus(ExecutionStatus.IN_PROGRESS);
        execution.setEndDateTime(null);

        ChecklistExecution saved = executionRepository.save(execution);
        log.info("Inspection {} of execution {} reopened", last.getCode(), executionId);
        return toDTO(saved);
    }

    public ChecklistExecutionDTO updateStatus(Long executionId, ExecutionStatus newStatus) {
        ChecklistExecution execution = findExecution(executionId);
        if (!execution.getStatus().nextStatuses().contains(newStatus)) {
            throw new InvalidStatusTransitionException();
        }
        execution.setStatus(newStatus);
        ChecklistExecution saved = executionRepository.save(execution);
        log.info("ChecklistExecution {} status updated to {}", executionId, newStatus);
        return toDTO(saved);
    }

    private Optional<ChecklistExecution> findInProgress(Long checklistId) {
        return executionRepository
                .findFirstByChecklistIdAndStatusOrderByCreatedAtDescIdDesc(checklistId, ExecutionStatus.IN_PROGRESS);
    }

    private void addInspections(ChecklistExecution execution, ChecklistVersion version) {
        execution.setVersion(version);
        if (!version.getHeaderValues().isEmpty()) {
            ChecklistExecutionPhase inspection = inspection(0, "Datos de cabecera");
            version.getHeaderValues().forEach(header -> inspection.addHeader(copyHeader(header)));
            execution.addPhase(inspection);
        }
        int order = 1;
        for (ChecklistListPhase listPhase : version.getPhases()) {
            ChecklistExecutionPhase inspection = inspection(order++, listPhase.getName());
            inspection.setColor(listPhase.getColor());
            inspection.setIcon(listPhase.getIcon());
            listPhase.getItems().forEach(item -> inspection.addItem(copyItem(item)));
            inspection.setElements(new ArrayList<>(listPhase.getElements().stream()
                    .map(element -> new ElementResult(element.name(), element.characteristics(), null, List.of()))
                    .toList()));
            execution.addPhase(inspection);
        }
    }

    private ChecklistExecutionPhase inspection(int order, String name) {
        ChecklistExecutionPhase inspection = new ChecklistExecutionPhase();
        inspection.setCode(String.format("I-%02d", order));
        inspection.setName(name);
        inspection.setPhaseOrder(order);
        return inspection;
    }

    private ChecklistExecutionHeader copyHeader(ChecklistHeaderValue header) {
        ChecklistExecutionHeader copy = new ChecklistExecutionHeader();
        copy.setHeaderCode(header.getHeaderCode());
        copy.setHeaderLabel(header.getHeaderLabel());
        copy.setHeaderType(header.getHeaderType());
        copy.setHeaderOrder(header.getHeaderOrder());
        copy.setRequired(header.getRequired());
        copy.setOptions(header.getOptions());
        return copy;
    }

    private ChecklistExecutionItem copyItem(ChecklistItem item) {
        ChecklistExecutionItem copy = new ChecklistExecutionItem();
        copy.setCode(item.getCode() != null ? item.getCode() : "ITEM_" + item.getItemOrder());
        copy.setDescription(item.getDescription());
        copy.setItemOrder(item.getItemOrder());
        copy.setItemType(item.getItemType());
        copy.setOptions(item.getOptions());
        copy.setRequired(item.getRequired());
        return copy;
    }

    private ChecklistExecution findExecution(Long executionId) {
        return executionRepository.findForUpdate(executionId)
                .orElseThrow(() -> new ResourceNotFoundException("ChecklistExecution", executionId));
    }

    private ChecklistExecution findOpenExecution(Long executionId) {
        ChecklistExecution execution = findExecution(executionId);
        if (execution.getStatus() != ExecutionStatus.IN_PROGRESS) {
            throw new ExecutionClosedException();
        }
        return execution;
    }

    private Optional<ChecklistExecutionPhase> currentInspection(ChecklistExecution execution) {
        return execution.getPhases().stream()
                .filter(inspection -> !inspection.isCompleted())
                .min(Comparator.comparing(ChecklistExecutionPhase::getPhaseOrder));
    }

    private Optional<ChecklistExecutionPhase> lastCompletedInspection(ChecklistExecution execution) {
        return execution.getPhases().stream()
                .filter(ChecklistExecutionPhase::isCompleted)
                .max(Comparator.comparing(ChecklistExecutionPhase::getPhaseOrder));
    }

    private boolean isReopenable(ChecklistExecution execution) {
        return execution.getStatus() == ExecutionStatus.IN_PROGRESS
                || execution.getStatus() == ExecutionStatus.COMPLETED;
    }

    private ChecklistExecutionPhase requireCurrent(ChecklistExecution execution, Long inspectionId) {
        return currentInspection(execution)
                .filter(inspection -> Objects.equals(inspection.getId(), inspectionId))
                .orElseThrow(() -> new InspectionRejectedException("Solo se puede modificar la inspecci\u00f3n actual"));
    }

    private Map<ChecklistExecutionHeader, String> readHeaderValues(ChecklistExecutionPhase inspection,
                                                                   Map<Long, String> values) {
        Map<ChecklistExecutionHeader, String> changes = new LinkedHashMap<>();
        if (values != null) {
            for (ChecklistExecutionHeader header : inspection.getHeaders()) {
                if (values.containsKey(header.getId())) {
                    changes.put(header, normalizeHeaderValue(header, values.get(header.getId())));
                }
            }
        }
        return changes;
    }

    private String normalizeHeaderValue(ChecklistExecutionHeader header, String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return null;
        }
        requireParsable(header.getHeaderType(), trimmed, header.getHeaderLabel());
        if (ChecklistHeaderType.SELECT.name().equals(header.getHeaderType())
                && !toHeaderDTO(header).getOptionList().contains(trimmed)) {
            throw new InspectionRejectedException(
                    "Valor no v\u00e1lido en '" + header.getHeaderLabel() + "': " + trimmed);
        }
        return trimmed;
    }

    private void requireParsable(String type, String value, String field) {
        try {
            if (ChecklistHeaderType.NUMBER.name().equals(type)) {
                new BigDecimal(value);
            } else if (ChecklistHeaderType.DATE.name().equals(type)) {
                LocalDate.parse(value);
            }
        } catch (NumberFormatException | DateTimeParseException e) {
            throw new InspectionRejectedException("Valor no v\u00e1lido en '" + field + "': " + value);
        }
    }

    private Map<ChecklistExecutionItem, ExecutionSaveDTO.ItemForm> readItemForms(
            ChecklistExecutionPhase inspection, Map<Long, ExecutionSaveDTO.ItemForm> forms) {
        Map<ChecklistExecutionItem, ExecutionSaveDTO.ItemForm> changes = new LinkedHashMap<>();
        if (forms != null) {
            for (ChecklistExecutionItem item : inspection.getItems()) {
                ExecutionSaveDTO.ItemForm form = forms.get(item.getId());
                if (form != null) {
                    if (!isCaptured(item)) {
                        requireAllowedAnswer(item, trimToNull(form.getValue()));
                    }
                    changes.put(item, form);
                }
            }
        }
        return changes;
    }

    private void requireAllowedAnswer(ChecklistExecutionItem item, String value) {
        if (value == null) {
            return;
        }
        if (ItemType.TEXT.name().equals(item.getItemType())) {
            return;
        }
        if (ItemType.NUMBER.name().equals(item.getItemType()) || ItemType.DATE.name().equals(item.getItemType())) {
            requireParsable(item.getItemType(), value, item.getDescription());
            return;
        }
        List<String> allowed = ItemType.SELECT.name().equals(item.getItemType())
                ? toItemDTO(item).getOptionList()
                : YES_NO_NA_ANSWERS;
        if (!allowed.contains(value)) {
            throw new InspectionRejectedException(
                    "Respuesta no v\u00e1lida en '" + item.getDescription() + "': " + value);
        }
    }

    private void requireFilled(ChecklistExecutionPhase inspection) {
        List<String> missing = new ArrayList<>();
        if (inspection.getInspectorName() == null) {
            missing.add("Inspector");
        }
        if (inspection.getInspectionDate() == null) {
            missing.add("Fecha");
        }
        inspection.getHeaders().stream()
                .filter(header -> Boolean.TRUE.equals(header.getRequired()) && header.getValue() == null)
                .forEach(header -> missing.add(header.getHeaderLabel()));
        inspection.getItems().stream()
                .filter(item -> Boolean.TRUE.equals(item.getRequired()) && item.getValue() == null)
                .forEach(item -> missing.add(item.getDescription()));
        inspection.getElements().forEach(element -> addMissing(element, missing));
        if (!missing.isEmpty()) {
            throw new InspectionRejectedException(
                    "No se puede completar la inspecci\u00f3n. Falta: " + String.join(", ", missing));
        }
    }

    private List<ElementResult> readElements(ChecklistExecutionPhase inspection,
                                             Map<Integer, ExecutionSaveDTO.ElementForm> forms) {
        List<ElementResult> elements = new ArrayList<>(inspection.getElements());
        if (forms != null) {
            for (int e = 0; e < elements.size(); e++) {
                ExecutionSaveDTO.ElementForm form = forms.get(e);
                if (form != null) {
                    elements.set(e, readElement(elements.get(e), form));
                }
            }
        }
        return elements;
    }

    private ElementResult readElement(ElementResult element, ExecutionSaveDTO.ElementForm form) {
        Integer quantity = readQuantity(element.name(), trimToNull(form.getQuantity()));
        List<List<String>> values = new ArrayList<>();
        for (int unit = 0; quantity != null && unit < quantity; unit++) {
            Map<Integer, String> submitted = form.getValues() == null ? null : form.getValues().get(unit);
            List<String> unitValues = new ArrayList<>();
            for (int c = 0; c < element.characteristics().size(); c++) {
                String value = submitted != null && submitted.containsKey(c)
                        ? trimToNull(submitted.get(c))
                        : element.value(unit, c);
                requireAllowedValue(element.characteristics().get(c), value,
                        element.name() + " " + (unit + 1));
                unitValues.add(value);
            }
            values.add(unitValues);
        }
        return new ElementResult(element.name(), element.characteristics(), quantity, values);
    }

    private Integer readQuantity(String element, String quantity) {
        if (quantity == null) {
            return null;
        }
        if (!quantity.matches("\\d{1,3}") || Integer.parseInt(quantity) > MAX_QUANTITY) {
            throw new InspectionRejectedException(
                    "La cantidad de '" + element + "' debe estar entre 0 y " + MAX_QUANTITY);
        }
        return Integer.valueOf(quantity);
    }

    private void requireAllowedValue(CharacteristicDefinition characteristic, String value, String unit) {
        if (value == null) {
            return;
        }
        String field = unit + ": " + characteristic.name();
        if (ItemType.SELECT.name().equals(characteristic.type())) {
            if (!List.of(characteristic.options().split("-")).contains(value)) {
                throw new InspectionRejectedException("Respuesta no v\u00e1lida en '" + field + "': " + value);
            }
        } else {
            requireParsable(characteristic.type(), value, field);
        }
    }

    private void addMissing(ElementResult element, List<String> missing) {
        if (element.quantity() == null) {
            missing.add("Cantidad de " + element.name());
            return;
        }
        for (int unit = 0; unit < element.quantity(); unit++) {
            for (int c = 0; c < element.characteristics().size(); c++) {
                if (element.characteristics().get(c).required() && element.value(unit, c) == null) {
                    missing.add(element.name() + " " + (unit + 1) + ": " + element.characteristics().get(c).name());
                }
            }
        }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ChecklistExecutionDTO toDTO(ChecklistExecution execution) {
        ChecklistExecutionDTO dto = new ChecklistExecutionDTO();
        dto.setId(execution.getId());
        dto.setChecklistId(execution.getChecklist().getId());
        dto.setChecklistCode(execution.getChecklist().getCode());
        dto.setChecklistName(execution.getChecklist().getName());
        if (execution.getVersion() != null) {
            dto.setVersionNumber(execution.getVersion().getVersionNumber());
            dto.setColor(execution.getVersion().getColor());
            dto.setIcon(execution.getVersion().getIcon());
        }
        dto.setStartDateTime(execution.getStartDateTime());
        dto.setEndDateTime(execution.getEndDateTime());
        dto.setStatus(execution.getStatus());
        dto.setCreatedAt(execution.getCreatedAt());
        dto.setCreatedByName(authorNames.of(execution.getCreatedBy()));
        dto.setUpdatedByName(authorNames.of(execution.getUpdatedBy()));
        dto.setUpdatedAt(execution.getUpdatedAt());
        dto.setPhases(execution.getPhases().stream()
                .map(this::toPhaseDTO)
                .toList());
        if (execution.getStatus() == ExecutionStatus.IN_PROGRESS) {
            currentInspection(execution).ifPresent(current -> dto.setCurrentInspectionId(current.getId()));
        }
        if (isReopenable(execution)) {
            lastCompletedInspection(execution).ifPresent(last -> dto.setReopenableInspectionId(last.getId()));
        }
        return dto;
    }

    private ChecklistExecutionPhaseDTO toPhaseDTO(ChecklistExecutionPhase phase) {
        ChecklistExecutionPhaseDTO dto = new ChecklistExecutionPhaseDTO();
        dto.setId(phase.getId());
        dto.setExecutionId(phase.getExecution().getId());
        dto.setCode(phase.getCode());
        dto.setName(phase.getName());
        dto.setColor(phase.getColor());
        dto.setIcon(phase.getIcon());
        dto.setPhaseOrder(phase.getPhaseOrder());
        dto.setInspectorName(phase.getInspectorName());
        dto.setInspectionDate(phase.getInspectionDate());
        dto.setCompletedAt(phase.getCompletedAt());
        dto.setCompletedByName(authorNames.of(phase.getCompletedBy()));
        dto.setObservations(phase.getObservations());
        dto.setHeaders(phase.getHeaders().stream()
                .map(this::toHeaderDTO)
                .toList());
        dto.setItems(phase.getItems().stream()
                .map(this::toItemDTO)
                .toList());
        dto.setElements(phase.getElements());
        return dto;
    }

    private ChecklistExecutionHeaderDTO toHeaderDTO(ChecklistExecutionHeader header) {
        ChecklistExecutionHeaderDTO dto = new ChecklistExecutionHeaderDTO();
        dto.setId(header.getId());
        dto.setHeaderCode(header.getHeaderCode());
        dto.setHeaderLabel(header.getHeaderLabel());
        dto.setHeaderType(header.getHeaderType());
        dto.setRequired(header.getRequired());
        dto.setOptions(header.getOptions());
        dto.setValue(header.getValue());
        return dto;
    }

    private ChecklistExecutionItemDTO toItemDTO(ChecklistExecutionItem item) {
        ChecklistExecutionItemDTO dto = new ChecklistExecutionItemDTO();
        dto.setId(item.getId());
        if (item.getExecutionPhase() != null) {
            dto.setExecutionPhaseId(item.getExecutionPhase().getId());
        }
        dto.setCode(item.getCode());
        dto.setDescription(item.getDescription());
        dto.setItemOrder(item.getItemOrder());
        dto.setItemType(item.getItemType());
        dto.setOptions(item.getOptions());
        dto.setRequired(item.getRequired());
        dto.setValue(item.getValue());
        dto.setObservations(item.getObservations());
        return dto;
    }
}
