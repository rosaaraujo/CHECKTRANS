package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import es.araujo.checktrans.audit.AuthorNames;
import es.araujo.checktrans.domain.Checklist;
import es.araujo.checktrans.dto.ChecklistHeaderValueDTO;
import es.araujo.checktrans.domain.template.ChecklistTemplateHeader;
import es.araujo.checktrans.domain.enums.ChecklistHeaderType;
import es.araujo.checktrans.domain.enums.ItemType;
import es.araujo.checktrans.domain.template.ChecklistItem;
import es.araujo.checktrans.domain.template.ChecklistPhase;
import es.araujo.checktrans.domain.template.ChecklistTemplate;
import es.araujo.checktrans.domain.template.ChecklistTemplateVersion;
import es.araujo.checktrans.dto.ChecklistCreateDTO;
import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.exception.ChecklistInUseException;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateVersionRepository;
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

@ExtendWith(MockitoExtension.class)
class ChecklistServiceTest {

    @Mock
    private ChecklistRepository checklistRepository;

    @Mock
    private ChecklistTemplateRepository templateRepository;

    @Mock
    private ChecklistTemplateVersionRepository versionRepository;

    @Mock
    private ChecklistExecutionRepository executionRepository;

    private ChecklistService checklistService;

    @BeforeEach
    void setUp() {
        checklistService = new ChecklistService(checklistRepository, templateRepository, versionRepository, executionRepository,
                mock(AuthorNames.class));
    }

    @Test
    void shouldCreateChecklist() {
        ChecklistCreateDTO createDTO = new ChecklistCreateDTO();
        createDTO.setCode("CT-001");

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
        when(checklistRepository.save(any(Checklist.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ChecklistDTO result = checklistService.create(createDTO);

        assertEquals(1, result.getItemCount());
        assertEquals("Elemento activo", result.getPhases().get(0).getItems().get(0).getDescription());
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
        ChecklistTemplateVersion version = versionWithItem("Elemento");
        version.addHeader(header);
        when(versionRepository.findFirstByTemplateIdAndActiveVersionTrue(1L)).thenReturn(Optional.of(version));
        when(checklistRepository.save(any(Checklist.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ChecklistHeaderValueDTO result = checklistService.create(createDTO).getHeaderValues().get(0);

        assertTrue(result.getRequired());
        assertEquals(List.of("Dia", "Noche"), result.getOptionList());
    }

    @Test
    void shouldKeepTheOriginTemplate_whenCreatedFromItsContent() {
        es.araujo.checktrans.domain.template.ChecklistTemplate template =
                mock(es.araujo.checktrans.domain.template.ChecklistTemplate.class);
        when(template.getActive()).thenReturn(true);
        when(template.getId()).thenReturn(5L);
        when(template.getName()).thenReturn("Camion");
        es.araujo.checktrans.domain.template.ChecklistTemplateVersion origin =
                mock(es.araujo.checktrans.domain.template.ChecklistTemplateVersion.class);
        when(origin.getTemplate()).thenReturn(template);
        when(origin.getVersionNumber()).thenReturn(3);
        when(versionRepository.findById(9L)).thenReturn(java.util.Optional.of(origin));
        when(checklistRepository.save(any(Checklist.class))).thenAnswer(invocation -> invocation.getArgument(0));
        es.araujo.checktrans.dto.ChecklistImportDTO importDTO = new es.araujo.checktrans.dto.ChecklistImportDTO();
        importDTO.setCode("CT-9");
        importDTO.setName("Lista");

        checklistService.createFromTemplateContent(importDTO, 9L);

        org.mockito.ArgumentCaptor<Checklist> saved = org.mockito.ArgumentCaptor.forClass(Checklist.class);
        verify(checklistRepository).save(saved.capture());
        org.junit.jupiter.api.Assertions.assertEquals(5L, saved.getValue().getTemplateId());
        org.junit.jupiter.api.Assertions.assertEquals(3, saved.getValue().getTemplateVersionNumber());
    }
}
