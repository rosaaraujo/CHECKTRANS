package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import es.araujo.checktrans.domain.Checklist;
import es.araujo.checktrans.dto.ChecklistHeaderValueDTO;
import es.araujo.checktrans.domain.template.ChecklistTemplateHeader;
import es.araujo.checktrans.domain.enums.ChecklistHeaderType;
import es.araujo.checktrans.domain.ChecklistHeaderValue;
import es.araujo.checktrans.domain.enums.ChecklistStatus;
import es.araujo.checktrans.domain.enums.ItemType;
import es.araujo.checktrans.domain.template.ChecklistItem;
import es.araujo.checktrans.domain.template.ChecklistPhase;
import es.araujo.checktrans.domain.template.ChecklistTemplate;
import es.araujo.checktrans.domain.template.ChecklistTemplateVersion;
import es.araujo.checktrans.dto.ChecklistCreateDTO;
import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistHeaderSaveDTO;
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
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Map;

@ExtendWith(MockitoExtension.class)
class ChecklistServiceTest {

    @Mock
    private ChecklistRepository checklistRepository;

    @Mock
    private ChecklistTemplateRepository templateRepository;

    @Mock
    private ChecklistTemplateVersionRepository versionRepository;

    @Mock
    private ChecklistTemplateHeaderRepository headerRepository;

    @Mock
    private ChecklistExecutionRepository executionRepository;

    private ChecklistService checklistService;

    @BeforeEach
    void setUp() {
        checklistService = new ChecklistService(checklistRepository, templateRepository, versionRepository, headerRepository, executionRepository);
    }

    @Test
    void shouldCreateChecklist() {
        ChecklistCreateDTO createDTO = new ChecklistCreateDTO();
        createDTO.setCode("CT-001");
        createDTO.setInspectorName("Inspector 1");
        createDTO.setCheckDate(LocalDateTime.now());

        when(checklistRepository.existsByCode("CT-001")).thenReturn(false);
        when(checklistRepository.save(any(Checklist.class))).thenAnswer(invocation -> {
            Checklist saved = invocation.getArgument(0);
            saved.setId(1L);
            saved.onCreate();
            return saved;
        });

        ChecklistDTO result = checklistService.create(createDTO);

        assertNotNull(result);
        assertEquals("CT-001", result.getCode());
        assertEquals(ChecklistStatus.DRAFT, result.getStatus());
        verify(checklistRepository).save(any(Checklist.class));
    }

    @Test
    void shouldCopyItemsFromActiveVersion_whenLatestVersionIsNotActive() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);
        template.setName("Plantilla");
        ChecklistTemplateVersion activeVersion = versionWithItem("Elemento activo");
        ChecklistTemplateVersion latestVersion = versionWithItem("Elemento sin activar");
        ChecklistCreateDTO createDTO = new ChecklistCreateDTO();
        createDTO.setCode("CT-001");
        createDTO.setTemplateId(1L);

        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(versionRepository.findFirstByTemplateIdAndActiveVersionTrue(1L)).thenReturn(Optional.of(activeVersion));
        lenient().when(versionRepository.findTopByTemplateIdOrderByVersionNumberDesc(1L)).thenReturn(Optional.of(latestVersion));
        when(headerRepository.findByTemplateIdOrderByHeaderOrderAsc(1L)).thenReturn(List.of());
        when(checklistRepository.save(any(Checklist.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ChecklistDTO result = checklistService.create(createDTO);

        assertEquals(1, result.getItems().size());
        assertEquals("Elemento activo", result.getItems().get(0).getDescription());
    }

    private ChecklistTemplateVersion versionWithItem(String description) {
        ChecklistItem item = new ChecklistItem();
        item.setCode("I1");
        item.setDescription(description);
        item.setItemType(ItemType.YES_NO_NA);
        item.setRequired(true);
        ChecklistPhase phase = new ChecklistPhase();
        phase.setName("Fase");
        phase.setPhaseOrder(1);
        phase.addItem(item);
        ChecklistTemplateVersion version = new ChecklistTemplateVersion();
        version.addPhase(phase);
        return version;
    }

    @Test
    void shouldThrowExceptionWhenCodeExists() {
        ChecklistCreateDTO createDTO = new ChecklistCreateDTO();
        createDTO.setCode("CT-001");

        when(checklistRepository.existsByCode("CT-001")).thenReturn(true);

        assertThrows(DuplicateCodeException.class, () -> checklistService.create(createDTO));
        verify(checklistRepository, never()).save(any());
    }

    @Test
    void shouldFindChecklistById() {
        Checklist checklist = new Checklist();
        checklist.setId(1L);
        checklist.setCode("CT-001");
        checklist.setInspectorName("Inspector 1");
        checklist.setCheckDate(LocalDateTime.now());
        checklist.setStatus(ChecklistStatus.DRAFT);
        checklist.onCreate();

        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));

        ChecklistDTO result = checklistService.findById(1L);

        assertNotNull(result);
        assertEquals("CT-001", result.getCode());
    }

    @Test
    void shouldThrowExceptionWhenNotFound() {
        when(checklistRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> checklistService.findById(999L));
    }

    @Test
    void shouldUpdateStatus() {
        Checklist checklist = new Checklist();
        checklist.setId(1L);
        checklist.setCode("CT-001");
        checklist.setInspectorName("Inspector 1");
        checklist.setCheckDate(LocalDateTime.now());
        checklist.setStatus(ChecklistStatus.DRAFT);
        checklist.onCreate();

        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));
        when(checklistRepository.save(any(Checklist.class))).thenReturn(checklist);

        ChecklistDTO result = checklistService.updateStatus(1L, ChecklistStatus.COMPLETED);

        assertNotNull(result);
        assertEquals(ChecklistStatus.COMPLETED, result.getStatus());
    }

    @Test
    void shouldRejectStatusChange_whenTransitionIsNotAllowed() {
        Map<ChecklistStatus, List<ChecklistStatus>> forbidden = Map.of(
                ChecklistStatus.DRAFT, List.of(ChecklistStatus.DRAFT, ChecklistStatus.APPROVED, ChecklistStatus.REJECTED),
                ChecklistStatus.COMPLETED, List.of(ChecklistStatus.DRAFT, ChecklistStatus.COMPLETED),
                ChecklistStatus.APPROVED, List.of(ChecklistStatus.values()),
                ChecklistStatus.REJECTED, List.of(ChecklistStatus.values()));

        forbidden.forEach((current, targets) -> targets.forEach(target -> {
            Checklist checklist = new Checklist();
            checklist.setStatus(current);
            when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));

            assertThrows(InvalidStatusTransitionException.class, () -> checklistService.updateStatus(1L, target));
            assertEquals(current, checklist.getStatus());
        }));
        verify(checklistRepository, never()).save(any());
    }

    @Test
    void shouldDeleteChecklist() {
        when(checklistRepository.existsById(1L)).thenReturn(true);

        checklistService.delete(1L);

        verify(checklistRepository).deleteById(1L);
    }

    @Test
    void shouldNotDeleteChecklist_whenItHasExecutions() {
        when(checklistRepository.existsById(1L)).thenReturn(true);
        when(executionRepository.existsByChecklistId(1L)).thenReturn(true);

        assertThrows(ChecklistInUseException.class, () -> checklistService.delete(1L));
        verify(checklistRepository, never()).deleteById(any());
    }

    @Test
    void shouldThrowExceptionWhenDeletingNotFound() {
        when(checklistRepository.existsById(999L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> checklistService.delete(999L));
    }

    @Test
    void shouldReturnPaginatedResults() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Checklist> emptyPage = new PageImpl<>(List.of(), pageable, 0);

        when(checklistRepository.findAll(pageable)).thenReturn(emptyPage);

        Page<ChecklistDTO> result = checklistService.findAll(pageable);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldSaveHeaderValues_whenChecklistIsDraft() {
        Checklist checklist = draftWithHeaders();
        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));

        checklistService.saveHeaderValues(1L, headerValues(Map.of(
                10L, " 1234-ABC ", 11L, "125.5", 12L, "2026-12-12", 99L, "ajeno")));

        assertEquals("1234-ABC", checklist.getHeaderValues().get(0).getValue());
        assertEquals("125.5", checklist.getHeaderValues().get(1).getValue());
        assertEquals("2026-12-12", checklist.getHeaderValues().get(2).getValue());
        verify(checklistRepository).save(checklist);
    }

    @Test
    void shouldClearHeaderValue_whenItArrivesBlank() {
        Checklist checklist = draftWithHeaders();
        checklist.getHeaderValues().get(0).setValue("1234-ABC");
        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));

        checklistService.saveHeaderValues(1L, headerValues(Map.of(10L, "  ")));

        assertNull(checklist.getHeaderValues().get(0).getValue());
    }

    @Test
    void shouldRejectAllValues_whenANumberOrDateIsInvalid() {
        Checklist checklist = draftWithHeaders();
        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));

        for (Map<Long, String> values : List.of(
                Map.of(10L, "1234-ABC", 11L, "mil"),
                Map.of(10L, "1234-ABC", 12L, "12/12/2026"))) {
            assertThrows(HeaderValueRejectedException.class,
                    () -> checklistService.saveHeaderValues(1L, headerValues(values)));
        }

        assertNull(checklist.getHeaderValues().get(0).getValue());
        verify(checklistRepository, never()).save(any());
    }

    @Test
    void shouldRejectHeaderValues_whenChecklistIsNotDraft() {
        Checklist checklist = draftWithHeaders();
        checklist.setStatus(ChecklistStatus.COMPLETED);
        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));

        assertThrows(HeaderValueRejectedException.class,
                () -> checklistService.saveHeaderValues(1L, headerValues(Map.of(10L, "1234-ABC"))));

        assertNull(checklist.getHeaderValues().get(0).getValue());
        verify(checklistRepository, never()).save(any());
    }

    @Test
    void shouldCopyRequiredAndOptions_whenCreatingFromTemplate() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);
        ChecklistTemplateHeader header = new ChecklistTemplateHeader();
        header.setCode("H1");
        header.setLabel("Turno");
        header.setHeaderOrder(1);
        header.setHeaderType(ChecklistHeaderType.SELECT);
        header.setOptions("Dia\r\n\r\n Noche ");
        header.setRequired(true);
        ChecklistCreateDTO createDTO = new ChecklistCreateDTO();
        createDTO.setCode("CT-001");
        createDTO.setTemplateId(1L);
        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(versionRepository.findFirstByTemplateIdAndActiveVersionTrue(1L))
                .thenReturn(Optional.of(versionWithItem("Elemento")));
        when(headerRepository.findByTemplateIdOrderByHeaderOrderAsc(1L)).thenReturn(List.of(header));
        when(checklistRepository.save(any(Checklist.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ChecklistHeaderValueDTO result = checklistService.create(createDTO).getHeaderValues().get(0);

        assertTrue(result.getRequired());
        assertEquals(List.of("Dia", "Noche"), result.getOptionList());
    }

    @Test
    void shouldRejectCompletion_whenARequiredHeaderIsEmpty() {
        Checklist checklist = draftWithHeaders();
        checklist.getHeaderValues().get(0).setRequired(true);
        checklist.getHeaderValues().get(1).setRequired(true);
        checklist.getHeaderValues().get(1).setValue("10");
        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));

        HeaderValueRejectedException exception = assertThrows(HeaderValueRejectedException.class,
                () -> checklistService.updateStatus(1L, ChecklistStatus.COMPLETED));

        assertEquals("No se puede completar la lista. Faltan datos de cabecera obligatorios: TEXT",
                exception.getMessage());
        assertEquals(ChecklistStatus.DRAFT, checklist.getStatus());
        verify(checklistRepository, never()).save(any());
    }

    @Test
    void shouldComplete_whenRequiredHeadersAreFilled() {
        Checklist checklist = draftWithHeaders();
        checklist.getHeaderValues().get(0).setRequired(true);
        checklist.getHeaderValues().get(0).setValue("1234-ABC");
        checklist.setCheckDate(LocalDateTime.now());
        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));
        when(checklistRepository.save(checklist)).thenReturn(checklist);

        checklistService.updateStatus(1L, ChecklistStatus.COMPLETED);

        assertEquals(ChecklistStatus.COMPLETED, checklist.getStatus());
    }

    private Checklist draftWithHeaders() {
        Checklist checklist = new Checklist();
        checklist.setId(1L);
        checklist.setStatus(ChecklistStatus.DRAFT);
        checklist.addHeaderValue(headerValue(10L, "TEXT"));
        checklist.addHeaderValue(headerValue(11L, "NUMBER"));
        checklist.addHeaderValue(headerValue(12L, "DATE"));
        return checklist;
    }

    private ChecklistHeaderValue headerValue(Long id, String type) {
        ChecklistHeaderValue headerValue = new ChecklistHeaderValue();
        headerValue.setId(id);
        headerValue.setHeaderType(type);
        headerValue.setHeaderLabel(type);
        return headerValue;
    }

    private ChecklistHeaderSaveDTO headerValues(Map<Long, String> values) {
        ChecklistHeaderSaveDTO dto = new ChecklistHeaderSaveDTO();
        dto.setValues(values);
        return dto;
    }
}
