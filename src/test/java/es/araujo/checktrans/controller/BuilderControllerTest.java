package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistImportDTO;
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.service.ChecklistService;
import es.araujo.checktrans.service.ChecklistTemplateService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BuilderController.class)
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser(roles = "ADMIN")
class BuilderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChecklistTemplateService templateService;

    @MockitoBean
    private ChecklistService checklistService;

    @Test
    void shouldShowThePaletteAndTheCanvasForATemplate() throws Exception {
        mockMvc.perform(get("/builder"))
                .andExpect(status().isOk())
                .andExpect(view().name("builder/form"))
                .andExpect(content().string(containsString("action=\"/builder/template\"")))
                .andExpect(content().string(containsString("data-piece=\"characteristic\"")))
                .andExpect(content().string(containsString("id=\"phase-template\"")));
    }

    @Test
    void shouldShowTheCanvasForAList() throws Exception {
        mockMvc.perform(get("/builder").param("type", "list"))
                .andExpect(content().string(containsString("action=\"/builder/list\"")));
    }

    @Test
    void shouldCreateATemplateWithItsContent() throws Exception {
        ChecklistTemplateDTO created = new ChecklistTemplateDTO();
        created.setId(5L);
        when(templateService.create(any(ChecklistTemplateCreateDTO.class))).thenReturn(created);

        mockMvc.perform(post("/builder/template")
                        .param("code", "T1")
                        .param("name", "Plantilla")
                        .param("phases[0].code", "F1")
                        .param("phases[0].name", "Cabina")
                        .param("phases[0].items[0].code", "I1")
                        .param("phases[0].items[0].description", "Luces")
                        .param("phases[0].items[0].itemType", "YES_NO_NA"))
                .andExpect(redirectedUrl("/templates/5"));

        ArgumentCaptor<ChecklistTemplateCreateDTO> sent = ArgumentCaptor.forClass(ChecklistTemplateCreateDTO.class);
        verify(templateService).create(sent.capture());
        assertEquals("Luces", sent.getValue().getPhases().get(0).getItems().get(0).getDescription());
    }

    @Test
    void shouldCreateAListIgnoringATemplateCode() throws Exception {
        ChecklistDTO created = new ChecklistDTO();
        created.setId(8L);
        when(checklistService.createFromImport(any(ChecklistImportDTO.class))).thenReturn(created);

        mockMvc.perform(post("/builder/list")
                        .param("code", "L1")
                        .param("name", "Lista")
                        .param("templateCode", "OTRA"))
                .andExpect(redirectedUrl("/checklists/8"));

        ArgumentCaptor<ChecklistImportDTO> sent = ArgumentCaptor.forClass(ChecklistImportDTO.class);
        verify(checklistService).createFromImport(sent.capture());
        assertEquals(null, sent.getValue().getTemplateCode());
    }

    @Test
    void shouldMarkTheFieldsWithErrorsAndSaveNothing() throws Exception {
        mockMvc.perform(post("/builder/list")
                        .param("code", "L1")
                        .param("name", "Lista")
                        .param("phases[0].code", "F1")
                        .param("phases[0].name", ""))
                .andExpect(view().name("builder/form"))
                .andExpect(content().string(containsString("No se ha guardado nada")))
                .andExpect(content().string(containsString("is-invalid")));

        verifyNoInteractions(checklistService);
    }

    @Test
    void shouldShowTheDuplicateCodeNextToTheField() throws Exception {
        when(templateService.create(any(ChecklistTemplateCreateDTO.class)))
                .thenThrow(new DuplicateCodeException("Plantilla", "T1"));

        mockMvc.perform(post("/builder/template").param("code", "T1").param("name", "Plantilla"))
                .andExpect(view().name("builder/form"))
                .andExpect(model().attributeHasFieldErrors("builder", "code"));
    }
}
