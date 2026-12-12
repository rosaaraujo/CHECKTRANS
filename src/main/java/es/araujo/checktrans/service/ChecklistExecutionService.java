package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.Checklist;
import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.ChecklistExecutionItem;
import es.araujo.checktrans.domain.ChecklistExecutionPhase;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ChecklistExecutionItemDTO;
import es.araujo.checktrans.dto.ChecklistExecutionPhaseDTO;
import es.araujo.checktrans.dto.ExecutionSaveDTO;
import es.araujo.checktrans.exception.ExecutionClosedException;
import es.araujo.checktrans.exception.RequiredItemsPendingException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ChecklistExecutionService {

    private static final Logger log = LoggerFactory.getLogger(ChecklistExecutionService.class);

    private final ChecklistExecutionRepository executionRepository;
    private final ChecklistRepository checklistRepository;

    public ChecklistExecutionService(ChecklistExecutionRepository executionRepository,
                                     ChecklistRepository checklistRepository) {
        this.executionRepository = executionRepository;
        this.checklistRepository = checklistRepository;
    }

    @Transactional(readOnly = true)
    public Page<ChecklistExecutionDTO> findAll(Pageable pageable) {
        return executionRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public ChecklistExecutionDTO findById(Long id) {
        ChecklistExecution execution = executionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ChecklistExecution", id));
        return toDTO(execution);
    }

    public ChecklistExecutionDTO startExecution(Long checklistId) {
        Checklist checklist = checklistRepository.findById(checklistId)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist", checklistId));

        Optional<ChecklistExecution> inProgress = executionRepository
                .findFirstByChecklistIdAndStatusOrderByCreatedAtDesc(checklistId, ExecutionStatus.IN_PROGRESS);
        if (inProgress.isPresent()) {
            return toDTO(inProgress.get());
        }

        ChecklistExecution execution = new ChecklistExecution();
        execution.setChecklist(checklist);
        execution.setStartDateTime(LocalDateTime.now());
        execution.setStatus(ExecutionStatus.IN_PROGRESS);

        if (checklist.getItems() != null) {
            Map<Integer, List<es.araujo.checktrans.domain.ChecklistItem>> itemsByPhase =
                    checklist.getItems().stream()
                            .collect(Collectors.groupingBy(
                                    item -> item.getPhaseOrder() != null ? item.getPhaseOrder() : 0));

            for (Map.Entry<Integer, List<es.araujo.checktrans.domain.ChecklistItem>> entry : itemsByPhase.entrySet()) {
                List<es.araujo.checktrans.domain.ChecklistItem> phaseItems = entry.getValue();
                String phaseName = phaseItems.stream()
                        .findFirst()
                        .map(item -> item.getPhaseName() != null ? item.getPhaseName() : "")
                        .orElse("");

                ChecklistExecutionPhase phase = new ChecklistExecutionPhase();
                phase.setCode("PHASE_" + entry.getKey());
                phase.setName(phaseName);
                phase.setPhaseOrder(entry.getKey());

                for (es.araujo.checktrans.domain.ChecklistItem checklistItem : phaseItems) {
                    ChecklistExecutionItem execItem = new ChecklistExecutionItem();
                    execItem.setCode(checklistItem.getCode() != null ? checklistItem.getCode() : "ITEM_" + checklistItem.getItemOrder());
                    execItem.setDescription(checklistItem.getDescription());
                    execItem.setItemOrder(checklistItem.getItemOrder());
                    execItem.setRequired(checklistItem.getRequired());
                    phase.addItem(execItem);
                }
                execution.addPhase(phase);
            }
        }

        ChecklistExecution saved = executionRepository.save(execution);
        log.info("ChecklistExecution started with id: {}", saved.getId());
        return toDTO(saved);
    }

    public ChecklistExecutionDTO saveItems(Long executionId, ExecutionSaveDTO saveDTO) {
        ChecklistExecution execution = findOpenExecution(executionId);

        execution.setObservations(saveDTO.getObservations());

        for (ChecklistExecutionPhase phase : execution.getPhases()) {
            applyPhaseObservations(phase, saveDTO.getPhaseObservations());
            applyItemValues(phase, saveDTO.getItems());
        }

        ChecklistExecution saved = executionRepository.save(execution);
        log.info("ChecklistExecution {} items saved", executionId);
        return toDTO(saved);
    }

    public ChecklistExecutionDTO complete(Long executionId) {
        ChecklistExecution execution = findOpenExecution(executionId);

        List<String> pendingItems = execution.getPhases().stream()
                .flatMap(phase -> phase.getItems().stream())
                .filter(this::isRequiredAndUnanswered)
                .map(ChecklistExecutionItem::getDescription)
                .toList();
        if (!pendingItems.isEmpty()) {
            throw new RequiredItemsPendingException(pendingItems);
        }

        execution.setStatus(ExecutionStatus.COMPLETED);
        execution.setEndDateTime(LocalDateTime.now());

        ChecklistExecution saved = executionRepository.save(execution);
        log.info("ChecklistExecution {} completed", executionId);
        return toDTO(saved);
    }

    private boolean isRequiredAndUnanswered(ChecklistExecutionItem item) {
        return Boolean.TRUE.equals(item.getRequired())
                && (item.getValue() == null || item.getValue().isBlank());
    }

    private ChecklistExecution findOpenExecution(Long executionId) {
        ChecklistExecution execution = executionRepository.findById(executionId)
                .orElseThrow(() -> new ResourceNotFoundException("ChecklistExecution", executionId));
        if (execution.getStatus() == ExecutionStatus.COMPLETED) {
            throw new ExecutionClosedException();
        }
        return execution;
    }

    private void applyPhaseObservations(ChecklistExecutionPhase phase, Map<Long, String> phaseObservations) {
        if (phaseObservations != null && phaseObservations.containsKey(phase.getId())) {
            phase.setObservations(phaseObservations.get(phase.getId()));
        }
    }

    private void applyItemValues(ChecklistExecutionPhase phase, Map<Long, ExecutionSaveDTO.ItemForm> itemForms) {
        if (itemForms == null) {
            return;
        }
        for (ChecklistExecutionItem item : phase.getItems()) {
            ExecutionSaveDTO.ItemForm itemForm = itemForms.get(item.getId());
            if (itemForm != null) {
                item.setValue(itemForm.getValue());
                item.setObservations(itemForm.getObservations());
            }
        }
    }

    private ChecklistExecutionDTO toDTO(ChecklistExecution execution) {
        ChecklistExecutionDTO dto = new ChecklistExecutionDTO();
        dto.setId(execution.getId());
        dto.setChecklistId(execution.getChecklist().getId());
        dto.setChecklistCode(execution.getChecklist().getCode());
        dto.setChecklistInspectorName(execution.getChecklist().getInspectorName());
        dto.setStartDateTime(execution.getStartDateTime());
        dto.setEndDateTime(execution.getEndDateTime());
        dto.setObservations(execution.getObservations());
        dto.setStatus(execution.getStatus());
        dto.setCreatedAt(execution.getCreatedAt());
        dto.setUpdatedAt(execution.getUpdatedAt());

        if (execution.getPhases() != null) {
            dto.setPhases(execution.getPhases().stream()
                    .map(this::toPhaseDTO)
                    .toList());
        }

        return dto;
    }

    private ChecklistExecutionPhaseDTO toPhaseDTO(ChecklistExecutionPhase phase) {
        ChecklistExecutionPhaseDTO dto = new ChecklistExecutionPhaseDTO();
        dto.setId(phase.getId());
        dto.setExecutionId(phase.getExecution().getId());
        dto.setCode(phase.getCode());
        dto.setName(phase.getName());
        dto.setPhaseOrder(phase.getPhaseOrder());
        dto.setObservations(phase.getObservations());

        if (phase.getItems() != null) {
            dto.setItems(phase.getItems().stream()
                    .map(this::toItemDTO)
                    .toList());
        }

        return dto;
    }

    private ChecklistExecutionItemDTO toItemDTO(ChecklistExecutionItem item) {
        ChecklistExecutionItemDTO dto = new ChecklistExecutionItemDTO();
        dto.setId(item.getId());
        dto.setExecutionPhaseId(item.getExecutionPhase().getId());
        dto.setCode(item.getCode());
        dto.setDescription(item.getDescription());
        dto.setItemOrder(item.getItemOrder());
        dto.setValue(item.getValue());
        dto.setObservations(item.getObservations());
        return dto;
    }
}
