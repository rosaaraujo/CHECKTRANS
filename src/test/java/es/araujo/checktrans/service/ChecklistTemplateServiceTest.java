package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import es.araujo.checktrans.audit.AuthorNames;
import es.araujo.checktrans.domain.enums.ChecklistHeaderType;
import es.araujo.checktrans.domain.enums.ItemType;
import es.araujo.checktrans.domain.template.ChecklistItem;
import es.araujo.checktrans.domain.template.ChecklistPhase;
import es.araujo.checktrans.domain.template.ChecklistTemplate;
import es.araujo.checktrans.domain.template.ChecklistTemplateHeader;
import es.araujo.checktrans.domain.template.ChecklistTemplateVersion;
import es.araujo.checktrans.dto.ChecklistPhaseCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateItemCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateVersionDTO;
import es.araujo.checktrans.exception.ConcurrentTemplateChangeException;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.exception.TemplateContentException;
import es.araujo.checktrans.repository.template.ChecklistTemplateRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateVersionRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ChecklistTemplateServiceTest {

    @Mock
    private ChecklistTemplateRepository templateRepository;

    @Mock
    private ChecklistTemplateVersionRepository versionRepository;

    private ChecklistTemplateService templateService;

    @BeforeEach
    void setUp() {
        templateService = new ChecklistTemplateService(templateRepository, versionRepository, mock(AuthorNames.class));
    }

    @Test
    void shouldCreateTemplateWithInitialVersion() {
        ChecklistTemplateCreateDTO createDTO = new ChecklistTemplateCreateDTO();
        createDTO.setCode("TMP-001");
        createDTO.setName("Inspeccion General");
        createDTO.setDescription("Descripcion");

        when(templateRepository.existsByCode("TMP-001")).thenReturn(false);
        when(templateRepository.save(any(ChecklistTemplate.class))).thenAnswer(invocation -> {
            ChecklistTemplate saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        ChecklistTemplateDTO result = templateService.create(createDTO);

        assertNotNull(result);
        assertEquals("TMP-001", result.getCode());
        assertEquals("Inspeccion General", result.getName());
        assertTrue(result.getActive());
        assertEquals(1, result.getCurrentVersionNumber());
        assertNotNull(result.getCurrentVersionDate());
        verify(templateRepository).save(any(ChecklistTemplate.class));
    }

    @Test
    void shouldThrowExceptionWhenCodeExistsOnCreate() {
        ChecklistTemplateCreateDTO createDTO = new ChecklistTemplateCreateDTO();
        createDTO.setCode("TMP-001");

        when(templateRepository.existsByCode("TMP-001")).thenReturn(true);

        assertThrows(DuplicateCodeException.class, () -> templateService.create(createDTO));
        verify(templateRepository, never()).save(any());
    }

    @Test
    void shouldFindById() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);
        template.setCode("TMP-001");
        template.setName("Inspeccion General");
        template.setActive(true);

        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));

        ChecklistTemplateDTO result = templateService.findById(1L);

        assertNotNull(result);
        assertEquals("TMP-001", result.getCode());
        assertEquals("Inspeccion General", result.getName());
        assertTrue(result.getActive());
    }

    @Test
    void shouldThrowExceptionWhenNotFound() {
        when(templateRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> templateService.findById(999L));
    }

    @Test
    void shouldUpdateTemplateAndCreateNewVersion() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);
        template.setCode("TMP-001");
        template.setName("Inspeccion General");
        template.setActive(true);

        ChecklistTemplateVersion existingVersion = new ChecklistTemplateVersion();
        existingVersion.setVersionNumber(1);
        existingVersion.setActiveVersion(true);
        template.addVersion(existingVersion);

        ChecklistTemplateCreateDTO updateDTO = new ChecklistTemplateCreateDTO();
        updateDTO.setCode("TMP-002");
        updateDTO.setName("Inspeccion Detallada");
        updateDTO.setDescription("Nueva descripcion");

        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(templateRepository.existsByCode("TMP-002")).thenReturn(false);
        when(versionRepository.findTopByTemplateIdOrderByVersionNumberDesc(1L))
                .thenReturn(Optional.of(existingVersion));
        when(templateRepository.save(any(ChecklistTemplate.class))).thenReturn(template);

        boolean changed = templateService.update(1L, updateDTO);

        assertTrue(changed);
        assertEquals("TMP-002", template.getCode());
        assertEquals("Inspeccion Detallada", template.getName());
        assertEquals(2, template.getVersions().get(1).getVersionNumber());
        verify(templateRepository).save(any(ChecklistTemplate.class));
    }

    @Test
    void shouldSaveHeadersPhasesAndItemsInScreenOrder_whenTemplateIsCreated() {
        ChecklistTemplateCreateDTO createDTO = fullContent();
        createDTO.getPhases().add(phase("F2", item("I1", "YES_NO_NA", null)));
        when(templateRepository.save(any(ChecklistTemplate.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<ChecklistTemplate> saved = ArgumentCaptor.forClass(ChecklistTemplate.class);

        templateService.create(createDTO);

        verify(templateRepository).save(saved.capture());
        ChecklistTemplateVersion version = saved.getValue().getVersions().get(0);
        assertEquals(1, version.getHeaders().get(0).getHeaderOrder());
        assertSame(version, version.getHeaders().get(0).getVersion());
        assertEquals(List.of(1, 2), version.getPhases().stream().map(ChecklistPhase::getPhaseOrder).toList());
        ChecklistItem listItem = version.getPhases().get(0).getItems().get(1);
        assertEquals(2, listItem.getItemOrder());
        assertEquals(ItemType.SELECT, listItem.getItemType());
        assertEquals("Bueno-Regular-Malo", listItem.getOptions());
    }

    @Test
    void shouldCreateNewVersionAndKeepThePreviousOne_whenContentChanges() {
        ChecklistTemplate template = storedTemplate();
        ChecklistTemplateVersion previous = template.getVersions().get(0);
        ChecklistTemplateCreateDTO updateDTO = fullContent();
        updateDTO.setBaseVersionId(10L);
        updateDTO.getPhases().get(0).getItems().remove(1);
        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(versionRepository.findTopByTemplateIdOrderByVersionNumberDesc(1L)).thenReturn(Optional.of(previous));

        boolean changed = templateService.update(1L, updateDTO);

        assertTrue(changed);
        ChecklistTemplateVersion created = template.getVersions().get(1);
        assertEquals(2, created.getVersionNumber());
        assertTrue(created.getActiveVersion());
        assertEquals(1, created.getPhases().get(0).getItems().size());
        assertEquals(1, created.getHeaders().size());
        assertFalse(previous.getActiveVersion());
        assertEquals(2, previous.getPhases().get(0).getItems().size());
    }

    @Test
    void shouldNotCreateVersion_whenNothingChanges() {
        ChecklistTemplate template = storedTemplate();
        ChecklistTemplateCreateDTO updateDTO = fullContent();
        updateDTO.setBaseVersionId(10L);
        updateDTO.setDescription("");
        updateDTO.getPhases().get(0).getItems().get(1).setOptions(" Bueno - Regular-Malo ");
        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));

        boolean changed = templateService.update(1L, updateDTO);

        assertFalse(changed);
        assertEquals(1, template.getVersions().size());
        verify(templateRepository, never()).save(any());
    }

    @Test
    void shouldRejectUpdate_whenAnotherVersionWasSavedMeanwhile() {
        ChecklistTemplate template = storedTemplate();
        ChecklistTemplateCreateDTO updateDTO = fullContent();
        updateDTO.setBaseVersionId(9L);
        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));

        assertThrows(ConcurrentTemplateChangeException.class, () -> templateService.update(1L, updateDTO));

        verify(templateRepository, never()).save(any());
    }

    @Test
    void shouldReportEveryDuplicateCode_whenContentRepeatsCodes() {
        ChecklistTemplateCreateDTO createDTO = fullContent();
        createDTO.getHeaders().add(header("H1"));
        createDTO.getPhases().add(phase("F1", item("I1", "YES_NO_NA", null), item("I1", "YES_NO_NA", null)));

        TemplateContentException exception = assertThrows(TemplateContentException.class,
                () -> templateService.create(createDTO));

        assertEquals(Set.of("headers[1].code", "phases[1].code", "phases[1].items[1].code"),
                exception.getErrors().keySet());
        verify(templateRepository, never()).save(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"Solo", "Bueno-", "Bueno--Malo", "Malo- Malo"})
    void shouldRejectListItem_whenOptionsAreNotValid(String options) {
        ChecklistTemplateCreateDTO createDTO = fullContent();
        createDTO.getPhases().get(0).getItems().get(1).setOptions(options);

        TemplateContentException exception = assertThrows(TemplateContentException.class,
                () -> templateService.create(createDTO));

        assertEquals(Set.of("phases[0].items[1].options"), exception.getErrors().keySet());
    }

    @Test
    void shouldReturnTheContentOfAnOldVersion() {
        ChecklistTemplate template = storedTemplate();
        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(versionRepository.findById(10L)).thenReturn(Optional.of(template.getVersions().get(0)));

        ChecklistTemplateCreateDTO content = templateService.findVersionContent(1L, 10L);

        assertEquals("H1", content.getHeaders().get(0).getCode());
        assertEquals(2, content.getPhases().get(0).getItems().size());
        assertEquals(10L, content.getBaseVersionId());
    }

    private ChecklistTemplate storedTemplate() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);
        template.setCode("TMP-001");
        template.setName("Inspeccion");

        ChecklistTemplateVersion version = new ChecklistTemplateVersion();
        version.setId(10L);
        version.setVersionNumber(1);
        version.setActiveVersion(true);
        template.addVersion(version);

        ChecklistTemplateHeader header = new ChecklistTemplateHeader();
        header.setCode("H1");
        header.setLabel("Matricula");
        header.setHeaderOrder(1);
        header.setHeaderType(ChecklistHeaderType.TEXT);
        header.setRequired(true);
        version.addHeader(header);

        ChecklistPhase phase = new ChecklistPhase();
        phase.setCode("F1");
        phase.setName("Fase F1");
        phase.setPhaseOrder(1);
        version.addPhase(phase);
        phase.addItem(storedItem("I1", ItemType.YES_NO_NA, null));
        phase.addItem(storedItem("I2", ItemType.SELECT, "Bueno-Regular-Malo"));
        return template;
    }

    private ChecklistItem storedItem(String code, ItemType type, String options) {
        ChecklistItem item = new ChecklistItem();
        item.setCode(code);
        item.setDescription("Item " + code);
        item.setItemType(type);
        item.setOptions(options);
        item.setRequired(true);
        return item;
    }

    private ChecklistTemplateCreateDTO fullContent() {
        ChecklistTemplateCreateDTO dto = new ChecklistTemplateCreateDTO();
        dto.setCode("TMP-001");
        dto.setName("Inspeccion");
        dto.getHeaders().add(header("H1"));
        dto.getPhases().add(phase("F1", item("I1", "YES_NO_NA", null),
                item("I2", "SELECT", "Bueno-Regular-Malo")));
        return dto;
    }

    private ChecklistTemplateHeaderCreateDTO header(String code) {
        ChecklistTemplateHeaderCreateDTO header = new ChecklistTemplateHeaderCreateDTO();
        header.setCode(code);
        header.setLabel("Matricula");
        header.setHeaderType("TEXT");
        header.setRequired(true);
        return header;
    }

    private ChecklistPhaseCreateDTO phase(String code, ChecklistTemplateItemCreateDTO... items) {
        ChecklistPhaseCreateDTO phase = new ChecklistPhaseCreateDTO();
        phase.setCode(code);
        phase.setName("Fase " + code);
        phase.getItems().addAll(List.of(items));
        return phase;
    }

    private ChecklistTemplateItemCreateDTO item(String code, String type, String options) {
        ChecklistTemplateItemCreateDTO item = new ChecklistTemplateItemCreateDTO();
        item.setCode(code);
        item.setDescription("Item " + code);
        item.setItemType(type);
        item.setOptions(options);
        item.setRequired(true);
        return item;
    }

    @Test
    void shouldThrowExceptionWhenCodeExistsOnUpdate() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);
        template.setCode("TMP-001");
        template.setName("Original");

        ChecklistTemplateCreateDTO updateDTO = new ChecklistTemplateCreateDTO();
        updateDTO.setCode("TMP-002");

        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(templateRepository.existsByCode("TMP-002")).thenReturn(true);

        assertThrows(DuplicateCodeException.class, () -> templateService.update(1L, updateDTO));
        verify(templateRepository, never()).save(any());
    }

    @Test
    void shouldAllowUpdateWithSameCode() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);
        template.setCode("TMP-001");
        template.setName("Original");

        ChecklistTemplateVersion existingVersion = new ChecklistTemplateVersion();
        existingVersion.setVersionNumber(1);
        existingVersion.setActiveVersion(true);
        template.addVersion(existingVersion);

        ChecklistTemplateCreateDTO updateDTO = new ChecklistTemplateCreateDTO();
        updateDTO.setCode("TMP-001");
        updateDTO.setName("Actualizado");
        updateDTO.setDescription("Desc");

        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(versionRepository.findTopByTemplateIdOrderByVersionNumberDesc(1L))
                .thenReturn(Optional.of(existingVersion));
        when(templateRepository.save(any(ChecklistTemplate.class))).thenReturn(template);

        boolean changed = templateService.update(1L, updateDTO);

        assertTrue(changed);
        assertEquals("TMP-001", template.getCode());
        assertEquals(2, template.getVersions().get(1).getVersionNumber());
        verify(templateRepository, never()).existsByCode(any());
    }

    @Test
    void shouldDeactivateTemplate() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);
        template.setActive(true);

        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(templateRepository.save(any(ChecklistTemplate.class))).thenReturn(template);

        templateService.deactivate(1L);

        assertFalse(template.getActive());
        verify(templateRepository).save(template);
    }

    @Test
    void shouldThrowExceptionWhenDeactivatingNotFound() {
        when(templateRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> templateService.deactivate(999L));
    }

    @Test
    void shouldReturnPaginatedResults() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<ChecklistTemplate> emptyPage = new PageImpl<>(List.of(), pageable, 0);

        when(templateRepository.findAll(pageable)).thenReturn(emptyPage);

        Page<ChecklistTemplateDTO> result = templateService.findAll(pageable);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldSearchByName() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<ChecklistTemplate> emptyPage = new PageImpl<>(List.of(), pageable, 0);

        when(templateRepository.findByNameContainingIgnoreCase("inspeccion", pageable)).thenReturn(emptyPage);

        Page<ChecklistTemplateDTO> result = templateService.searchByName("inspeccion", pageable);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldFindVersionsByTemplateId() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);
        template.setCode("TMP-001");

        ChecklistTemplateVersion version = new ChecklistTemplateVersion();
        version.setId(10L);
        version.setTemplate(template);
        version.setVersionNumber(1);
        version.setActiveVersion(true);

        when(templateRepository.existsById(1L)).thenReturn(true);
        when(versionRepository.findByTemplateIdOrderByVersionNumberDesc(1L))
                .thenReturn(List.of(version));

        List<ChecklistTemplateVersionDTO> result = templateService.findVersionsByTemplateId(1L);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).getId());
        assertEquals(1, result.get(0).getVersionNumber());
        assertTrue(result.get(0).getActiveVersion());
    }

    @Test
    void shouldThrowExceptionWhenFindingVersionsForNonExistentTemplate() {
        when(templateRepository.existsById(999L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> templateService.findVersionsByTemplateId(999L));
    }

    @Test
    void shouldFindVersionById() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);
        template.setCode("TMP-001");

        ChecklistTemplateVersion version = new ChecklistTemplateVersion();
        version.setId(10L);
        version.setTemplate(template);
        version.setVersionNumber(2);

        when(templateRepository.existsById(1L)).thenReturn(true);
        when(versionRepository.findById(10L)).thenReturn(Optional.of(version));

        ChecklistTemplateVersionDTO result = templateService.findVersionById(1L, 10L);

        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertEquals(2, result.getVersionNumber());
    }

    @Test
    void shouldThrowExceptionWhenVersionNotFound() {
        when(templateRepository.existsById(1L)).thenReturn(true);
        when(versionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> templateService.findVersionById(1L, 999L));
    }

    @Test
    void shouldThrowExceptionWhenVersionNotBelongingToTemplate() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);

        ChecklistTemplate otherTemplate = new ChecklistTemplate();
        otherTemplate.setId(2L);

        ChecklistTemplateVersion version = new ChecklistTemplateVersion();
        version.setId(10L);
        version.setTemplate(otherTemplate);

        when(templateRepository.existsById(1L)).thenReturn(true);
        when(versionRepository.findById(10L)).thenReturn(Optional.of(version));

        assertThrows(ResourceNotFoundException.class,
                () -> templateService.findVersionById(1L, 10L));
    }
}
