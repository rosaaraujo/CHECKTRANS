package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import es.araujo.checktrans.domain.enums.ChecklistHeaderType;
import es.araujo.checktrans.domain.template.ChecklistTemplate;
import es.araujo.checktrans.domain.template.ChecklistTemplateHeader;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderDTO;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.repository.template.ChecklistTemplateHeaderRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChecklistTemplateHeaderServiceTest {

    @Mock
    private ChecklistTemplateHeaderRepository headerRepository;

    @Mock
    private ChecklistTemplateRepository templateRepository;

    private ChecklistTemplateHeaderService headerService;

    @BeforeEach
    void setUp() {
        headerService = new ChecklistTemplateHeaderService(headerRepository, templateRepository);
    }

    @Test
    void shouldCreateHeader() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);

        ChecklistTemplateHeaderCreateDTO createDTO = new ChecklistTemplateHeaderCreateDTO();
        createDTO.setCode("HDR-001");
        createDTO.setLabel("Matricula");
        createDTO.setHeaderOrder(1);
        createDTO.setHeaderType("TEXT");
        createDTO.setRequired(true);

        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(headerRepository.existsByTemplateIdAndCode(1L, "HDR-001")).thenReturn(false);
        when(headerRepository.save(any(ChecklistTemplateHeader.class))).thenAnswer(invocation -> {
            ChecklistTemplateHeader saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        ChecklistTemplateHeaderDTO result = headerService.create(1L, createDTO);

        assertNotNull(result);
        assertEquals("HDR-001", result.getCode());
        assertEquals("Matricula", result.getLabel());
        assertEquals(1, result.getHeaderOrder());
        assertTrue(result.getRequired());
        verify(headerRepository).save(any(ChecklistTemplateHeader.class));
    }

    @Test
    void shouldAutoAssignHeaderOrderWhenNull() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);

        ChecklistTemplateHeader existingHeader = new ChecklistTemplateHeader();
        existingHeader.setHeaderOrder(3);

        ChecklistTemplateHeaderCreateDTO createDTO = new ChecklistTemplateHeaderCreateDTO();
        createDTO.setCode("HDR-002");
        createDTO.setLabel("Nueva Cabecera");
        createDTO.setHeaderOrder(null);
        createDTO.setHeaderType("TEXT");
        createDTO.setRequired(false);

        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(headerRepository.existsByTemplateIdAndCode(1L, "HDR-002")).thenReturn(false);
        when(headerRepository.findTopByTemplateIdOrderByHeaderOrderDesc(1L))
                .thenReturn(Optional.of(existingHeader));
        when(headerRepository.save(any(ChecklistTemplateHeader.class))).thenAnswer(invocation -> {
            ChecklistTemplateHeader saved = invocation.getArgument(0);
            saved.setId(11L);
            return saved;
        });

        ChecklistTemplateHeaderDTO result = headerService.create(1L, createDTO);

        assertNotNull(result);
        assertEquals(4, result.getHeaderOrder());
        verify(headerRepository).save(any(ChecklistTemplateHeader.class));
    }

    @Test
    void shouldAutoAssignHeaderOrderOneWhenNoHeaders() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);

        ChecklistTemplateHeaderCreateDTO createDTO = new ChecklistTemplateHeaderCreateDTO();
        createDTO.setCode("HDR-001");
        createDTO.setLabel("Primera Cabecera");
        createDTO.setHeaderOrder(null);
        createDTO.setHeaderType("TEXT");
        createDTO.setRequired(false);

        when(templateRepository.findById(1L)).thenReturn(Optional.of(template));
        when(headerRepository.existsByTemplateIdAndCode(1L, "HDR-001")).thenReturn(false);
        when(headerRepository.findTopByTemplateIdOrderByHeaderOrderDesc(1L))
                .thenReturn(Optional.empty());
        when(headerRepository.save(any(ChecklistTemplateHeader.class))).thenAnswer(invocation -> {
            ChecklistTemplateHeader saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        ChecklistTemplateHeaderDTO result = headerService.create(1L, createDTO);

        assertNotNull(result);
        assertEquals(1, result.getHeaderOrder());
        verify(headerRepository).save(any(ChecklistTemplateHeader.class));
    }

    @Test
    void shouldThrowExceptionWhenCodeExistsOnCreate() {
        when(templateRepository.findById(1L)).thenReturn(Optional.of(new ChecklistTemplate()));
        when(headerRepository.existsByTemplateIdAndCode(1L, "HDR-001")).thenReturn(true);

        ChecklistTemplateHeaderCreateDTO createDTO = new ChecklistTemplateHeaderCreateDTO();
        createDTO.setCode("HDR-001");

        assertThrows(DuplicateCodeException.class, () -> headerService.create(1L, createDTO));
        verify(headerRepository, never()).save(any());
    }

    @Test
    void shouldFindHeadersByTemplateId() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);

        ChecklistTemplateHeader header = new ChecklistTemplateHeader();
        header.setId(10L);
        header.setTemplate(template);
        header.setCode("HDR-001");
        header.setLabel("Matricula");
        header.setHeaderOrder(1);
        header.setHeaderType(ChecklistHeaderType.TEXT);

        when(templateRepository.existsById(1L)).thenReturn(true);
        when(headerRepository.findByTemplateIdOrderByHeaderOrderAsc(1L)).thenReturn(List.of(header));

        List<ChecklistTemplateHeaderDTO> result = headerService.findByTemplateId(1L);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("HDR-001", result.get(0).getCode());
    }

    @Test
    void shouldFindHeaderById() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);

        ChecklistTemplateHeader header = new ChecklistTemplateHeader();
        header.setId(10L);
        header.setTemplate(template);
        header.setCode("HDR-001");
        header.setHeaderType(ChecklistHeaderType.TEXT);

        when(headerRepository.findByTemplateIdAndId(1L, 10L)).thenReturn(Optional.of(header));

        ChecklistTemplateHeaderDTO result = headerService.findById(1L, 10L);

        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertEquals("HDR-001", result.getCode());
    }

    @Test
    void shouldThrowExceptionWhenHeaderNotFound() {
        when(headerRepository.findByTemplateIdAndId(1L, 999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> headerService.findById(1L, 999L));
    }

    @Test
    void shouldKeepCurrentOrder_whenOrderIsEmptyOnUpdate() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);
        ChecklistTemplateHeader header = new ChecklistTemplateHeader();
        header.setTemplate(template);
        header.setCode("HDR-001");
        header.setHeaderOrder(3);
        ChecklistTemplateHeaderCreateDTO updateDTO = new ChecklistTemplateHeaderCreateDTO();
        updateDTO.setCode("HDR-001");
        updateDTO.setLabel("Nueva");
        updateDTO.setHeaderType("TEXT");
        when(headerRepository.findByTemplateIdAndId(1L, 10L)).thenReturn(Optional.of(header));
        when(headerRepository.save(header)).thenReturn(header);

        ChecklistTemplateHeaderDTO result = headerService.update(1L, 10L, updateDTO);

        assertEquals(3, result.getHeaderOrder());
        assertEquals("Nueva", result.getLabel());
    }

    @Test
    void shouldUpdateHeader() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);

        ChecklistTemplateHeader header = new ChecklistTemplateHeader();
        header.setId(10L);
        header.setTemplate(template);
        header.setCode("HDR-001");
        header.setLabel("Original");
        header.setHeaderOrder(1);
        header.setRequired(false);

        ChecklistTemplateHeaderCreateDTO updateDTO = new ChecklistTemplateHeaderCreateDTO();
        updateDTO.setCode("HDR-002");
        updateDTO.setLabel("Actualizado");
        updateDTO.setHeaderOrder(2);
        updateDTO.setHeaderType("TEXT");
        updateDTO.setRequired(true);

        when(headerRepository.findByTemplateIdAndId(1L, 10L)).thenReturn(Optional.of(header));
        when(headerRepository.existsByTemplateIdAndCode(1L, "HDR-002")).thenReturn(false);
        when(headerRepository.save(any(ChecklistTemplateHeader.class))).thenReturn(header);

        ChecklistTemplateHeaderDTO result = headerService.update(1L, 10L, updateDTO);

        assertNotNull(result);
        assertEquals("HDR-002", result.getCode());
        assertEquals("Actualizado", result.getLabel());
        assertEquals(2, result.getHeaderOrder());
        assertTrue(result.getRequired());
    }

    @Test
    void shouldThrowExceptionWhenCodeExistsOnUpdate() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);

        ChecklistTemplateHeader header = new ChecklistTemplateHeader();
        header.setId(10L);
        header.setTemplate(template);
        header.setCode("HDR-001");

        ChecklistTemplateHeaderCreateDTO updateDTO = new ChecklistTemplateHeaderCreateDTO();
        updateDTO.setCode("HDR-002");

        when(headerRepository.findByTemplateIdAndId(1L, 10L)).thenReturn(Optional.of(header));
        when(headerRepository.existsByTemplateIdAndCode(1L, "HDR-002")).thenReturn(true);

        assertThrows(DuplicateCodeException.class,
                () -> headerService.update(1L, 10L, updateDTO));
        verify(headerRepository, never()).save(any());
    }

    @Test
    void shouldAllowUpdateWithSameCode() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);

        ChecklistTemplateHeader header = new ChecklistTemplateHeader();
        header.setId(10L);
        header.setTemplate(template);
        header.setCode("HDR-001");
        header.setLabel("Original");
        header.setHeaderOrder(1);
        header.setRequired(false);

        ChecklistTemplateHeaderCreateDTO updateDTO = new ChecklistTemplateHeaderCreateDTO();
        updateDTO.setCode("HDR-001");
        updateDTO.setLabel("Actualizado");
        updateDTO.setHeaderOrder(1);
        updateDTO.setHeaderType("TEXT");
        updateDTO.setRequired(true);

        when(headerRepository.findByTemplateIdAndId(1L, 10L)).thenReturn(Optional.of(header));
        when(headerRepository.save(any(ChecklistTemplateHeader.class))).thenReturn(header);

        ChecklistTemplateHeaderDTO result = headerService.update(1L, 10L, updateDTO);

        assertNotNull(result);
        assertEquals("HDR-001", result.getCode());
        assertEquals("Actualizado", result.getLabel());
        verify(headerRepository, never()).existsByTemplateIdAndCode(any(), any());
    }

    @Test
    void shouldDeleteHeader() {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setId(1L);

        ChecklistTemplateHeader header = new ChecklistTemplateHeader();
        header.setId(10L);
        header.setTemplate(template);

        when(headerRepository.findByTemplateIdAndId(1L, 10L)).thenReturn(Optional.of(header));

        headerService.delete(1L, 10L);

        verify(headerRepository).delete(header);
    }
}
