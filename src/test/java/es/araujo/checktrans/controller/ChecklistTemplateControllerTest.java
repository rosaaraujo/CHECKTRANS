package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import es.araujo.checktrans.dto.ChecklistPhaseCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateItemCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateVersionDTO;
import es.araujo.checktrans.exception.ConcurrentTemplateChangeException;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.exception.TemplateContentException;
import es.araujo.checktrans.service.ChecklistTemplateService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.security.test.context.support.WithMockUser;

@WebMvcTest(ChecklistTemplateController.class)
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser(roles = "ADMIN")
class ChecklistTemplateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChecklistTemplateService templateService;

    @Test
    void shouldShowListPage() throws Exception {
        Page<ChecklistTemplateDTO> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        when(templateService.findAll(any(Pageable.class))).thenReturn(emptyPage);

        mockMvc.perform(get("/templates"))
                .andExpect(status().isOk())
                .andExpect(view().name("template/list"))
                .andExpect(model().attributeExists("templates"));
    }

    @Test
    void shouldShowCreateForm() throws Exception {
        mockMvc.perform(get("/templates/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("template/form"))
                .andExpect(model().attributeExists("template"));
    }

    @Test
    void shouldCreateTemplate() throws Exception {
        ChecklistTemplateDTO dto = new ChecklistTemplateDTO();
        dto.setId(1L);
        dto.setCode("TMP-001");
        dto.setName("Inspeccion General");

        when(templateService.create(any(ChecklistTemplateCreateDTO.class))).thenReturn(dto);

        mockMvc.perform(post("/templates")
                        .param("code", "TMP-001")
                        .param("name", "Inspeccion General")
                        .param("description", "Descripcion"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/templates/1"));
    }

    @Test
    void shouldReturnFormOnValidationErrors() throws Exception {
        mockMvc.perform(post("/templates")
                        .param("code", "")
                        .param("name", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("template/form"));
    }

    @Test
    void shouldShowDetailPage() throws Exception {
        ChecklistTemplateDTO dto = new ChecklistTemplateDTO();
        dto.setId(1L);
        dto.setCode("TMP-001");
        dto.setName("Inspeccion General");

        when(templateService.findById(1L)).thenReturn(dto);
        when(templateService.findContent(1L)).thenReturn(templateContent());

        mockMvc.perform(get("/templates/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("template/detail"))
                .andExpect(model().attributeExists("template"));
    }

    @Test
    void shouldOfferDeactivation_onlyWhenTemplateIsActive() throws Exception {
        ChecklistTemplateDTO active = new ChecklistTemplateDTO();
        active.setId(1L);
        active.setActive(true);
        ChecklistTemplateDTO inactive = new ChecklistTemplateDTO();
        inactive.setId(2L);
        inactive.setActive(false);
        when(templateService.findById(1L)).thenReturn(active);
        when(templateService.findById(2L)).thenReturn(inactive);
        when(templateService.findContent(any(Long.class))).thenReturn(templateContent());

        mockMvc.perform(get("/templates/1"))
                .andExpect(content().string(containsString("action=\"/templates/1/deactivate\"")));
        mockMvc.perform(get("/templates/2"))
                .andExpect(content().string(not(containsString("/deactivate"))));
    }

    @Test
    void shouldShowEditForm() throws Exception {
        ChecklistTemplateDTO dto = new ChecklistTemplateDTO();
        dto.setId(1L);
        dto.setCode("TMP-001");
        dto.setName("Inspeccion General");

        when(templateService.findById(1L)).thenReturn(dto);
        when(templateService.findContent(1L)).thenReturn(templateContent());

        mockMvc.perform(get("/templates/1/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("template/form"))
                .andExpect(model().attributeExists("template"))
                .andExpect(model().attributeExists("templateId"));
    }

    @Test
    void shouldReturnFormOnDuplicateCodeOnCreate() throws Exception {
        when(templateService.create(any(ChecklistTemplateCreateDTO.class)))
                .thenThrow(new DuplicateCodeException("Template", "TMP-001"));

        mockMvc.perform(post("/templates")
                        .param("code", "TMP-001")
                        .param("name", "Inspeccion"))
                .andExpect(status().isOk())
                .andExpect(view().name("template/form"));
    }

    @Test
    void shouldReturnFormOnDuplicateCodeOnUpdate() throws Exception {
        when(templateService.update(any(Long.class), any(ChecklistTemplateCreateDTO.class)))
                .thenThrow(new DuplicateCodeException("Template", "TMP-002"));

        mockMvc.perform(post("/templates/1/edit")
                        .param("code", "TMP-002")
                        .param("name", "Inspeccion Detallada"))
                .andExpect(status().isOk())
                .andExpect(view().name("template/form"))
                .andExpect(model().attributeExists("templateId"));
    }

    @Test
    void shouldUpdateTemplate() throws Exception {
        when(templateService.update(any(Long.class), any(ChecklistTemplateCreateDTO.class)))
                .thenReturn(true);

        mockMvc.perform(post("/templates/1/edit")
                        .param("code", "TMP-002")
                        .param("name", "Inspeccion Detallada")
                        .param("description", "Nueva descripcion"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/templates/1"));
    }

    @Test
    void shouldReturnEditFormOnValidationErrors() throws Exception {
        mockMvc.perform(post("/templates/1/edit")
                        .param("code", "")
                        .param("name", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("template/form"))
                .andExpect(model().attributeExists("templateId"));
    }

    @Test
    void shouldDeactivateTemplate() throws Exception {
        doNothing().when(templateService).deactivate(1L);

        mockMvc.perform(post("/templates/1/deactivate"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/templates"));
    }

    @Test
    void shouldShowVersionHistory() throws Exception {
        ChecklistTemplateDTO templateDto = new ChecklistTemplateDTO();
        templateDto.setId(1L);
        templateDto.setCode("TMP-001");

        when(templateService.findById(1L)).thenReturn(templateDto);
        when(templateService.findVersionsByTemplateId(1L)).thenReturn(List.of());

        mockMvc.perform(get("/templates/1/versions"))
                .andExpect(status().isOk())
                .andExpect(view().name("template/versions"))
                .andExpect(model().attributeExists("template"))
                .andExpect(model().attributeExists("versions"));
    }

    @Test
    void shouldShowVersionDetail() throws Exception {
        ChecklistTemplateVersionDTO versionDto = new ChecklistTemplateVersionDTO();
        versionDto.setId(10L);
        versionDto.setTemplateId(1L);
        versionDto.setVersionNumber(2);

        when(templateService.findVersionById(1L, 10L)).thenReturn(versionDto);
        when(templateService.findVersionContent(1L, 10L)).thenReturn(templateContent());

        mockMvc.perform(get("/templates/1/versions/10"))
                .andExpect(status().isOk())
                .andExpect(view().name("template/version-detail"))
                .andExpect(model().attributeExists("version"));
    }

    @Test
    void shouldShowWholeTemplateInOneForm_whenEditing() throws Exception {
        when(templateService.findContent(1L)).thenReturn(templateContent());

        mockMvc.perform(get("/templates/1/edit"))
                .andExpect(content().string(containsString("name=\"headers[0].code\"")))
                .andExpect(content().string(containsString("name=\"phases[0].name\"")))
                .andExpect(content().string(containsString("name=\"phases[0].items[0].description\"")))
                .andExpect(content().string(containsString("/js/template-editor.js")));
    }

    @Test
    void shouldShowCollapsibleSectionsWithButtonsAtTheBottom_whenEditing() throws Exception {
        when(templateService.findContent(1L)).thenReturn(templateContent());

        String html = mockMvc.perform(get("/templates/1/edit"))
                .andReturn().getResponse().getContentAsString();

        assertTrue(html.contains("data-bs-target=\"#section-data\""));
        assertTrue(html.contains("data-bs-target=\"#section-headers\""));
        assertTrue(html.contains("data-bs-target=\"#section-phases\""));
        assertTrue(html.lastIndexOf("Guardar") > html.indexOf("data-action=\"add-phase\""));
    }

    @Test
    void shouldShowErrorNextToItemField_whenNestedValueIsMissing() throws Exception {
        mockMvc.perform(post("/templates")
                        .param("code", "TMP-001")
                        .param("name", "Inspeccion")
                        .param("phases[0].code", "F1")
                        .param("phases[0].name", "Fase")
                        .param("phases[0].items[0].code", "")
                        .param("phases[0].items[0].description", "Texto escrito")
                        .param("phases[0].items[0].itemType", "YES_NO_NA"))
                .andExpect(status().isOk())
                .andExpect(view().name("template/form"))
                .andExpect(content().string(containsString("El c\u00f3digo del item es obligatorio")))
                .andExpect(content().string(containsString("Texto escrito")));
        verify(templateService, never()).create(any());
    }

    @Test
    void shouldShowContentErrors_whenServiceRejectsThem() throws Exception {
        when(templateService.create(any(ChecklistTemplateCreateDTO.class))).thenThrow(
                new TemplateContentException(Map.of("headers[0].code", "Codigo repetido")));

        mockMvc.perform(post("/templates")
                        .param("code", "TMP-001")
                        .param("name", "Inspeccion")
                        .param("headers[0].code", "H1")
                        .param("headers[0].label", "Matricula")
                        .param("headers[0].headerType", "TEXT"))
                .andExpect(view().name("template/form"))
                .andExpect(content().string(containsString("Codigo repetido")));
    }

    @Test
    void shouldShowWarning_whenAnotherPersonSavedTheTemplate() throws Exception {
        when(templateService.update(any(Long.class), any(ChecklistTemplateCreateDTO.class)))
                .thenThrow(new ConcurrentTemplateChangeException());

        mockMvc.perform(post("/templates/1/edit").param("code", "TMP-001").param("name", "Inspeccion"))
                .andExpect(view().name("template/form"))
                .andExpect(content().string(containsString("Otra persona ha guardado la plantilla")));
    }

    @Test
    void shouldBindMoreThan256Items() throws Exception {
        ChecklistTemplateDTO created = new ChecklistTemplateDTO();
        created.setId(1L);
        ArgumentCaptor<ChecklistTemplateCreateDTO> sent = ArgumentCaptor.forClass(ChecklistTemplateCreateDTO.class);
        when(templateService.create(sent.capture())).thenReturn(created);
        MockHttpServletRequestBuilder request = post("/templates")
                .param("code", "TMP-001")
                .param("name", "Inspeccion")
                .param("phases[0].code", "F1")
                .param("phases[0].name", "Fase");
        for (int i = 0; i < 300; i++) {
            request.param("phases[0].items[" + i + "].code", "I" + i)
                    .param("phases[0].items[" + i + "].description", "Item")
                    .param("phases[0].items[" + i + "].itemType", "YES_NO_NA");
        }

        mockMvc.perform(request).andExpect(redirectedUrl("/templates/1"));

        assertEquals(300, sent.getValue().getPhases().get(0).getItems().size());
    }

    private ChecklistTemplateCreateDTO templateContent() {
        ChecklistTemplateHeaderCreateDTO header = new ChecklistTemplateHeaderCreateDTO();
        header.setCode("H1");
        header.setLabel("Matricula");
        header.setHeaderType("TEXT");
        ChecklistTemplateItemCreateDTO item = new ChecklistTemplateItemCreateDTO();
        item.setCode("I1");
        item.setDescription("Luces");
        item.setItemType("SELECT");
        item.setOptions("Bien-Mal");
        ChecklistPhaseCreateDTO phase = new ChecklistPhaseCreateDTO();
        phase.setCode("F1");
        phase.setName("Exterior");
        phase.getItems().add(item);
        ChecklistTemplateCreateDTO content = new ChecklistTemplateCreateDTO();
        content.setCode("TMP-001");
        content.setName("Inspeccion");
        content.getHeaders().add(header);
        content.getPhases().add(phase);
        return content;
    }
}
