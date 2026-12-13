package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import es.araujo.checktrans.domain.Checklist;
import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.ChecklistExecutionItem;
import es.araujo.checktrans.domain.ChecklistExecutionPhase;
import es.araujo.checktrans.domain.enums.ChecklistStatus;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ExecutionSaveDTO;
import es.araujo.checktrans.exception.ExecutionClosedException;
import es.araujo.checktrans.exception.RequiredItemsPendingException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ChecklistExecutionServiceTest {

    @Mock
    private ChecklistExecutionRepository executionRepository;

    @Mock
    private ChecklistRepository checklistRepository;

    private ChecklistExecutionService executionService;

    @BeforeEach
    void setUp() {
        executionService = new ChecklistExecutionService(executionRepository, checklistRepository);
    }

    @Test
    void shouldStartExecution() {
        Checklist checklist = new Checklist();
        checklist.setId(1L);
        checklist.setCode("CT-001");
        checklist.setInspectorName("Inspector 1");
        checklist.setCheckDate(LocalDateTime.now());
        checklist.setStatus(ChecklistStatus.DRAFT);
        checklist.onCreate();

        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));
        when(executionRepository.save(any(ChecklistExecution.class))).thenAnswer(invocation -> {
            ChecklistExecution saved = invocation.getArgument(0);
            saved.setId(1L);
            saved.onCreate();
            return saved;
        });

        ChecklistExecutionDTO result = executionService.startExecution(1L);

        assertNotNull(result);
        assertEquals(ExecutionStatus.IN_PROGRESS, result.getStatus());
        assertEquals(1L, result.getChecklistId());
        assertEquals("CT-001", result.getChecklistCode());
        assertNotNull(result.getStartDateTime());
        verify(executionRepository).save(any(ChecklistExecution.class));
    }

    @Test
    void shouldReopenExecution_whenOneIsInProgress() {
        Checklist checklist = new Checklist();
        checklist.setId(1L);
        checklist.setCode("CT-001");
        ChecklistExecution inProgress = new ChecklistExecution();
        inProgress.setId(7L);
        inProgress.setChecklist(checklist);
        inProgress.setStatus(ExecutionStatus.IN_PROGRESS);

        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));
        when(executionRepository.findFirstByChecklistIdAndStatusOrderByCreatedAtDesc(1L, ExecutionStatus.IN_PROGRESS))
                .thenReturn(Optional.of(inProgress));

        ChecklistExecutionDTO result = executionService.startExecution(1L);

        assertEquals(7L, result.getId());
        verify(executionRepository, never()).save(any());
    }

    @Test
    void shouldThrowExceptionWhenChecklistNotFound() {
        when(checklistRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> executionService.startExecution(999L));
        verify(executionRepository, never()).save(any());
    }

    @Test
    void shouldFindExecutionById() {
        Checklist checklist = new Checklist();
        checklist.setId(1L);
        checklist.setCode("CT-001");
        checklist.setInspectorName("Inspector 1");
        checklist.setCheckDate(LocalDateTime.now());
        checklist.setStatus(ChecklistStatus.DRAFT);
        checklist.onCreate();

        ChecklistExecution execution = new ChecklistExecution();
        execution.setId(1L);
        execution.setChecklist(checklist);
        execution.setStartDateTime(LocalDateTime.now());
        execution.setStatus(ExecutionStatus.IN_PROGRESS);
        execution.onCreate();

        when(executionRepository.findById(1L)).thenReturn(Optional.of(execution));

        ChecklistExecutionDTO result = executionService.findById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("CT-001", result.getChecklistCode());
    }

    @Test
    void shouldThrowExceptionWhenExecutionNotFound() {
        when(executionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> executionService.findById(999L));
    }

    @Test
    void shouldReturnPaginatedResults() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<ChecklistExecution> emptyPage = new PageImpl<>(List.of(), pageable, 0);

        when(executionRepository.findAllByOrderByCreatedAtDesc(pageable)).thenReturn(emptyPage);

        Page<ChecklistExecutionDTO> result = executionService.findAll(pageable);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldCompleteExecution() {
        Checklist checklist = new Checklist();
        checklist.setId(1L);
        checklist.setCode("CT-001");
        checklist.setInspectorName("Inspector 1");
        checklist.setCheckDate(LocalDateTime.now());
        checklist.setStatus(ChecklistStatus.DRAFT);
        checklist.onCreate();

        ChecklistExecution execution = new ChecklistExecution();
        execution.setId(1L);
        execution.setChecklist(checklist);
        execution.setStartDateTime(LocalDateTime.now());
        execution.setStatus(ExecutionStatus.IN_PROGRESS);
        execution.onCreate();

        when(executionRepository.findById(1L)).thenReturn(Optional.of(execution));
        when(executionRepository.save(any(ChecklistExecution.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ChecklistExecutionDTO result = executionService.complete(1L);

        assertNotNull(result);
        assertEquals(ExecutionStatus.COMPLETED, result.getStatus());
        assertNotNull(result.getEndDateTime());
    }

    @Test
    void shouldNotSaveItems_whenExecutionIsCompleted() {
        ChecklistExecution execution = completedExecution();
        ExecutionSaveDTO saveDTO = new ExecutionSaveDTO();
        saveDTO.setObservations("Cambio tardio");
        when(executionRepository.findById(1L)).thenReturn(Optional.of(execution));

        assertThrows(ExecutionClosedException.class, () -> executionService.saveItems(1L, saveDTO));
        assertNull(execution.getObservations());
        verify(executionRepository, never()).save(any());
    }

    @Test
    void shouldNotComplete_whenExecutionIsAlreadyCompleted() {
        ChecklistExecution execution = completedExecution();
        LocalDateTime endDateTime = execution.getEndDateTime();
        when(executionRepository.findById(1L)).thenReturn(Optional.of(execution));

        assertThrows(ExecutionClosedException.class, () -> executionService.complete(1L));
        assertEquals(endDateTime, execution.getEndDateTime());
        verify(executionRepository, never()).save(any());
    }

    private ChecklistExecution completedExecution() {
        ChecklistExecution execution = new ChecklistExecution();
        execution.setId(1L);
        execution.setStatus(ExecutionStatus.COMPLETED);
        execution.setEndDateTime(LocalDateTime.of(2026, 1, 1, 10, 0));
        return execution;
    }

    @Test
    void shouldCopyRequiredToExecutionItems_whenStarting() {
        es.araujo.checktrans.domain.ChecklistItem checklistItem = new es.araujo.checktrans.domain.ChecklistItem();
        checklistItem.setDescription("Permiso");
        checklistItem.setItemOrder(1);
        checklistItem.setRequired(true);
        Checklist checklist = new Checklist();
        checklist.setId(1L);
        es.araujo.checktrans.domain.ChecklistListPhase listPhase = new es.araujo.checktrans.domain.ChecklistListPhase();
        listPhase.setPhaseOrder(1);
        listPhase.addItem(checklistItem);
        es.araujo.checktrans.domain.ChecklistVersion version = new es.araujo.checktrans.domain.ChecklistVersion();
        version.setVersionNumber(1);
        version.addPhase(listPhase);
        checklist.addVersion(version);
        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));
        when(executionRepository.save(any(ChecklistExecution.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<ChecklistExecution> captor = ArgumentCaptor.forClass(ChecklistExecution.class);

        executionService.startExecution(1L);

        verify(executionRepository).save(captor.capture());
        assertTrue(captor.getValue().getPhases().get(0).getItems().get(0).getRequired());
    }

    @Test
    void shouldNotComplete_whenRequiredItemsArePending() {
        ChecklistExecutionPhase phase = new ChecklistExecutionPhase();
        phase.addItem(executionItem("Permiso", true, null));
        phase.addItem(executionItem("Estiba", false, null));
        phase.addItem(executionItem("Seguro", true, "NA"));
        ChecklistExecution execution = new ChecklistExecution();
        execution.setStatus(ExecutionStatus.IN_PROGRESS);
        execution.addPhase(phase);
        when(executionRepository.findById(1L)).thenReturn(Optional.of(execution));

        RequiredItemsPendingException exception =
                assertThrows(RequiredItemsPendingException.class, () -> executionService.complete(1L));

        assertEquals("Faltan elementos obligatorios por responder: Permiso", exception.getMessage());
        assertEquals(ExecutionStatus.IN_PROGRESS, execution.getStatus());
        verify(executionRepository, never()).save(any());
    }

    private ChecklistExecutionItem executionItem(String description, boolean required, String value) {
        ChecklistExecutionItem item = new ChecklistExecutionItem();
        item.setDescription(description);
        item.setRequired(required);
        item.setValue(value);
        return item;
    }

    @Test
    void shouldSaveItems() {
        Checklist checklist = new Checklist();
        checklist.setId(1L);
        checklist.setCode("CT-001");
        checklist.setInspectorName("Inspector 1");
        checklist.setCheckDate(LocalDateTime.now());
        checklist.setStatus(ChecklistStatus.DRAFT);
        checklist.onCreate();

        ChecklistExecutionPhase phase = new ChecklistExecutionPhase();
        phase.setId(1L);
        phase.setCode("PHASE_1");
        phase.setName("Fase 1");
        phase.setPhaseOrder(1);

        ChecklistExecutionItem item = new ChecklistExecutionItem();
        item.setId(1L);
        item.setCode("ITEM_1");
        item.setDescription("Item 1");
        item.setItemOrder(1);
        phase.addItem(item);

        ChecklistExecution execution = new ChecklistExecution();
        execution.setId(1L);
        execution.setChecklist(checklist);
        execution.setStartDateTime(LocalDateTime.now());
        execution.setStatus(ExecutionStatus.IN_PROGRESS);
        execution.onCreate();
        execution.addPhase(phase);

        ExecutionSaveDTO saveDTO = new ExecutionSaveDTO();
        saveDTO.setObservations("Obs ejecucion");

        ExecutionSaveDTO.ItemForm itemForm = new ExecutionSaveDTO.ItemForm();
        itemForm.setValue("SI");
        itemForm.setObservations("Obs item");
        saveDTO.setItems(Map.of(1L, itemForm));
        saveDTO.setPhaseObservations(Map.of(1L, "Obs fase"));

        when(executionRepository.findById(1L)).thenReturn(Optional.of(execution));
        when(executionRepository.save(any(ChecklistExecution.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ChecklistExecutionDTO result = executionService.saveItems(1L, saveDTO);

        assertNotNull(result);
        assertEquals("Obs ejecucion", result.getObservations());
        assertEquals(1, result.getPhases().size());
        assertEquals(1, result.getPhases().get(0).getItems().size());
        assertEquals("SI", result.getPhases().get(0).getItems().get(0).getValue());
        assertEquals("Obs item", result.getPhases().get(0).getItems().get(0).getObservations());
        assertEquals("Obs fase", result.getPhases().get(0).getObservations());
    }
}
