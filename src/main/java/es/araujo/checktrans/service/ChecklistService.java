package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.Checklist;
import es.araujo.checktrans.domain.ChecklistHeaderValue;
import es.araujo.checktrans.domain.ChecklistItem;
import es.araujo.checktrans.domain.enums.ChecklistHeaderType;
import es.araujo.checktrans.domain.enums.ChecklistStatus;
import es.araujo.checktrans.domain.template.ChecklistTemplate;
import es.araujo.checktrans.domain.template.ChecklistTemplateHeader;
import es.araujo.checktrans.domain.template.ChecklistTemplateVersion;
import es.araujo.checktrans.dto.ChecklistCreateDTO;
import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistHeaderSaveDTO;
import es.araujo.checktrans.dto.ChecklistHeaderValueDTO;
import es.araujo.checktrans.dto.ChecklistItemDTO;
import es.araujo.checktrans.exception.ChecklistInUseException;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.exception.HeaderValueRejectedException;
import es.araujo.checktrans.exception.InvalidStatusTransitionException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateHeaderRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateVersionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ChecklistService {

    private static final Logger log = LoggerFactory.getLogger(ChecklistService.class);

    private final ChecklistRepository checklistRepository;
    private final ChecklistTemplateRepository templateRepository;
    private final ChecklistTemplateVersionRepository versionRepository;
    private final ChecklistTemplateHeaderRepository headerRepository;
    private final ChecklistExecutionRepository executionRepository;

    public ChecklistService(ChecklistRepository checklistRepository,
                            ChecklistTemplateRepository templateRepository,
                            ChecklistTemplateVersionRepository versionRepository,
                            ChecklistTemplateHeaderRepository headerRepository,
                            ChecklistExecutionRepository executionRepository) {
        this.checklistRepository = checklistRepository;
        this.templateRepository = templateRepository;
        this.versionRepository = versionRepository;
        this.headerRepository = headerRepository;
        this.executionRepository = executionRepository;
    }

    @Transactional(readOnly = true)
    public Page<ChecklistDTO> findAll(Pageable pageable) {
        log.debug("Finding all checklists with pagination: {}", pageable);
        return checklistRepository.findAll(pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public ChecklistDTO findById(Long id) {
        log.debug("Finding checklist by id: {}", id);
        Checklist checklist = checklistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist", id));
        return toDTO(checklist);
    }

    public ChecklistDTO create(ChecklistCreateDTO createDTO) {
        log.debug("Creating checklist with code: {}", createDTO.getCode());

        if (checklistRepository.existsByCode(createDTO.getCode())) {
            throw new DuplicateCodeException("Checklist", createDTO.getCode());
        }

        Checklist checklist = new Checklist();
        checklist.setCode(createDTO.getCode());
        checklist.setInspectorName(createDTO.getInspectorName());
        checklist.setCheckDate(createDTO.getCheckDate());
        checklist.setObservations(createDTO.getObservations());
        checklist.setStatus(ChecklistStatus.DRAFT);

        if (createDTO.getTemplateId() != null) {
            ChecklistTemplate template = templateRepository.findById(createDTO.getTemplateId())
                    .orElseThrow(() -> new ResourceNotFoundException("Plantilla", createDTO.getTemplateId()));
            checklist.setTemplateId(template.getId());
            checklist.setTemplateName(template.getName());

            ChecklistTemplateVersion activeVersion = versionRepository
                    .findFirstByTemplateIdAndActiveVersionTrue(template.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Versi\u00f3n activa no encontrada"));

            int globalOrder = 1;
            for (es.araujo.checktrans.domain.template.ChecklistPhase phase
                    : activeVersion.getPhases()) {
                for (es.araujo.checktrans.domain.template.ChecklistItem templateItem : phase.getItems()) {
                    ChecklistItem item = new ChecklistItem();
                    item.setCode(templateItem.getCode());
                    item.setDescription(templateItem.getDescription());
                    item.setItemType(templateItem.getItemType().name());
                    item.setRequired(templateItem.getRequired());
                    item.setItemOrder(globalOrder++);
                    item.setPhaseOrder(phase.getPhaseOrder());
                    item.setPhaseName(phase.getName());
                    checklist.addItem(item);
                }
            }

            List<ChecklistTemplateHeader> headers = headerRepository
                    .findByTemplateIdOrderByHeaderOrderAsc(template.getId());
            for (ChecklistTemplateHeader header : headers) {
                ChecklistHeaderValue headerValue = new ChecklistHeaderValue();
                headerValue.setHeaderId(header.getId());
                headerValue.setHeaderCode(header.getCode());
                headerValue.setHeaderLabel(header.getLabel());
                headerValue.setHeaderType(header.getHeaderType().name());
                headerValue.setHeaderOrder(header.getHeaderOrder());
                headerValue.setValue(null);
                headerValue.setRequired(header.getRequired());
                headerValue.setOptions(header.getOptions());
                checklist.addHeaderValue(headerValue);
            }
        }
        if (createDTO.getItems() != null) {
            for (ChecklistItemDTO itemDTO : createDTO.getItems()) {
                ChecklistItem item = new ChecklistItem();
                item.setDescription(itemDTO.getDescription());
                item.setIsPass(itemDTO.getIsPass());
                item.setObservations(itemDTO.getObservations());
                item.setItemOrder(itemDTO.getItemOrder());
                item.setPhaseOrder(0);
                item.setPhaseName("");
                checklist.addItem(item);
            }
        }

        Checklist saved = checklistRepository.save(checklist);
        log.info("Checklist created with id: {}", saved.getId());
        return toDTO(saved);
    }

    public ChecklistDTO updateStatus(Long id, ChecklistStatus newStatus) {
        log.debug("Updating status for checklist {} to {}", id, newStatus);
        Checklist checklist = checklistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist", id));
        if (!checklist.getStatus().nextStatuses().contains(newStatus)) {
            throw new InvalidStatusTransitionException();
        }
        if (newStatus == ChecklistStatus.COMPLETED) {
            requireHeaderValues(checklist);
        }
        checklist.setStatus(newStatus);
        Checklist saved = checklistRepository.save(checklist);
        log.info("Checklist {} status updated to {}", id, newStatus);
        return toDTO(saved);
    }

    public void saveHeaderValues(Long id, ChecklistHeaderSaveDTO saveDTO) {
        log.debug("Saving header values for checklist {}", id);
        Checklist checklist = checklistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist", id));
        if (checklist.getStatus() != ChecklistStatus.DRAFT) {
            throw new HeaderValueRejectedException(
                    "Solo se pueden cambiar los datos de cabecera de una lista en borrador");
        }

        Map<ChecklistHeaderValue, String> changes = new LinkedHashMap<>();
        for (ChecklistHeaderValue headerValue : checklist.getHeaderValues()) {
            if (saveDTO.getValues().containsKey(headerValue.getId())) {
                String value = saveDTO.getValues().get(headerValue.getId());
                changes.put(headerValue, normalizeHeaderValue(headerValue, value));
            }
        }
        changes.forEach(ChecklistHeaderValue::setValue);

        checklistRepository.save(checklist);
        log.info("Header values saved for checklist {}", id);
    }

    private String normalizeHeaderValue(ChecklistHeaderValue headerValue, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        try {
            if (ChecklistHeaderType.NUMBER.name().equals(headerValue.getHeaderType())) {
                new BigDecimal(trimmed);
            } else if (ChecklistHeaderType.DATE.name().equals(headerValue.getHeaderType())) {
                LocalDate.parse(trimmed);
            }
        } catch (NumberFormatException | DateTimeParseException e) {
            throw new HeaderValueRejectedException(
                    "Valor no v\u00e1lido en '" + headerValue.getHeaderLabel() + "': " + trimmed);
        }
        return trimmed;
    }

    private void requireHeaderValues(Checklist checklist) {
        String missing = checklist.getHeaderValues().stream()
                .filter(headerValue -> Boolean.TRUE.equals(headerValue.getRequired()))
                .filter(headerValue -> headerValue.getValue() == null)
                .map(ChecklistHeaderValue::getHeaderLabel)
                .collect(Collectors.joining(", "));
        if (!missing.isEmpty()) {
            throw new HeaderValueRejectedException(
                    "No se puede completar la lista. Faltan datos de cabecera obligatorios: " + missing);
        }
    }

    public void delete(Long id) {
        log.debug("Deleting checklist: {}", id);
        if (!checklistRepository.existsById(id)) {
            throw new ResourceNotFoundException("Checklist", id);
        }
        if (executionRepository.existsByChecklistId(id)) {
            throw new ChecklistInUseException();
        }
        checklistRepository.deleteById(id);
        log.info("Checklist deleted: {}", id);
    }

    @Transactional(readOnly = true)
    public Page<ChecklistDTO> searchByInspector(String inspectorName, Pageable pageable) {
        return checklistRepository
                .findByInspectorNameContainingIgnoreCase(inspectorName, pageable)
                .map(this::toDTO);
    }

    private ChecklistDTO toDTO(Checklist checklist) {
        ChecklistDTO dto = new ChecklistDTO();
        dto.setId(checklist.getId());
        dto.setCode(checklist.getCode());
        dto.setInspectorName(checklist.getInspectorName());
        dto.setCheckDate(checklist.getCheckDate());
        dto.setStatus(checklist.getStatus());
        dto.setObservations(checklist.getObservations());
        dto.setCreatedAt(checklist.getCreatedAt());
        dto.setUpdatedAt(checklist.getUpdatedAt());
        dto.setTemplateId(checklist.getTemplateId());
        dto.setTemplateName(checklist.getTemplateName());

        if (checklist.getItems() != null) {
            List<ChecklistItemDTO> itemDTOs = checklist.getItems().stream()
                    .map(this::toItemDTO)
                    .toList();
            dto.setItems(itemDTOs);
            dto.setItemCount(itemDTOs.size());
            dto.setPhaseCount((int) itemDTOs.stream()
                    .map(ChecklistItemDTO::getPhaseName)
                    .filter(n -> n != null && !n.isBlank())
                    .distinct()
                    .count());
        }

        if (checklist.getHeaderValues() != null) {
            List<ChecklistHeaderValueDTO> headerDTOs = checklist.getHeaderValues().stream()
                    .map(this::toHeaderValueDTO)
                    .toList();
            dto.setHeaderValues(headerDTOs);
            dto.setHeaderCount(headerDTOs.size());
        }

        return dto;
    }

    private ChecklistItemDTO toItemDTO(ChecklistItem item) {
        ChecklistItemDTO dto = new ChecklistItemDTO();
        dto.setId(item.getId());
        dto.setCode(item.getCode());
        dto.setDescription(item.getDescription());
        dto.setIsPass(item.getIsPass());
        dto.setObservations(item.getObservations());
        dto.setItemOrder(item.getItemOrder());
        dto.setItemType(item.getItemType());
        dto.setRequired(item.getRequired());
        dto.setPhaseOrder(item.getPhaseOrder());
        dto.setPhaseName(item.getPhaseName());
        return dto;
    }

    private ChecklistHeaderValueDTO toHeaderValueDTO(ChecklistHeaderValue headerValue) {
        ChecklistHeaderValueDTO dto = new ChecklistHeaderValueDTO();
        dto.setId(headerValue.getId());
        dto.setHeaderId(headerValue.getHeaderId());
        dto.setHeaderCode(headerValue.getHeaderCode());
        dto.setHeaderLabel(headerValue.getHeaderLabel());
        dto.setHeaderType(headerValue.getHeaderType());
        dto.setValue(headerValue.getValue());
        dto.setHeaderOrder(headerValue.getHeaderOrder());
        dto.setRequired(headerValue.getRequired());
        dto.setOptions(headerValue.getOptions());
        return dto;
    }
}
