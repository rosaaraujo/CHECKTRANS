package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.dto.ChecklistPhaseCreateDTO;
import es.araujo.checktrans.dto.ChecklistImportDTO;
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.exception.ConcurrentTemplateChangeException;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.service.ChecklistService;
import es.araujo.checktrans.service.ChecklistTemplateService;
import java.util.List;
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

    @Test
    void shouldOpenAListWithItsContent() throws Exception {
        ChecklistPhaseCreateDTO phase = new ChecklistPhaseCreateDTO();
        phase.setCode("F1");
        phase.setName("Cabina");
        ChecklistEditDTO content = new ChecklistEditDTO();
        content.setCode("L1");
        content.setName("Lista");
        content.setBaseVersionId(3L);
        content.getPhases().add(phase);
        when(checklistService.findContent(8L)).thenReturn(content);

        mockMvc.perform(get("/builder/list/8"))
                .andExpect(content().string(containsString("action=\"/builder/list/8\"")))
                .andExpect(content().string(containsString("name=\"baseVersionId\" value=\"3\"")))
                .andExpect(content().string(containsString("data-confirm-required=\"true\"")))
                .andExpect(content().string(containsString("value=\"Cabina\"")));
    }

    @Test
    void shouldSaveTheChangesOfATemplate() throws Exception {
        when(templateService.update(eq(5L), any(ChecklistTemplateCreateDTO.class))).thenReturn(true);

        mockMvc.perform(post("/builder/template/5")
                        .param("code", "T1")
                        .param("name", "Plantilla")
                        .param("baseVersionId", "2"))
                .andExpect(redirectedUrl("/templates/5"))
                .andExpect(flash().attribute("success", "Plantilla actualizada correctamente"));

        ArgumentCaptor<ChecklistTemplateCreateDTO> sent = ArgumentCaptor.forClass(ChecklistTemplateCreateDTO.class);
        verify(templateService).update(eq(5L), sent.capture());
        assertEquals(2L, sent.getValue().getBaseVersionId());
    }

    @Test
    void shouldSayWhenThereWereNoChangesInAList() throws Exception {
        mockMvc.perform(post("/builder/list/8").param("code", "L1").param("name", "Lista"))
                .andExpect(redirectedUrl("/checklists/8"))
                .andExpect(flash().attribute("success", "No hab\u00eda cambios que guardar"));
    }

    @Test
    void shouldNotOverwriteTheChangesOfSomeoneElse() throws Exception {
        when(templateService.update(eq(5L), any(ChecklistTemplateCreateDTO.class)))
                .thenThrow(new ConcurrentTemplateChangeException());

        mockMvc.perform(post("/builder/template/5").param("code", "T1").param("name", "Plantilla"))
                .andExpect(view().name("builder/form"))
                .andExpect(model().attributeExists("formError"))
                .andExpect(content().string(containsString("action=\"/builder/template/5\"")));
    }

    @Test
    void shouldLoadTheContentOfATemplateIntoANewList() throws Exception {
        ChecklistTemplateDTO template = new ChecklistTemplateDTO();
        template.setId(5L);
        template.setCode("PL-1");
        template.setName("Camion");
        template.setActive(true);
        ChecklistPhaseCreateDTO phase = new ChecklistPhaseCreateDTO();
        phase.setCode("F1");
        phase.setName("Cabina");
        ChecklistTemplateCreateDTO templateContent = new ChecklistTemplateCreateDTO();
        templateContent.setName("Camion");
        templateContent.setBaseVersionId(9L);
        templateContent.getPhases().add(phase);
        when(templateService.findById(5L)).thenReturn(template);
        when(templateService.findContent(5L)).thenReturn(templateContent);
        when(templateService.findActive()).thenReturn(List.of(template));

        mockMvc.perform(get("/builder").param("type", "list").param("templateId", "5"))
                .andExpect(content().string(containsString("PL-1 - Camion")))
                .andExpect(content().string(containsString("value=\"Cabina\"")))
                .andExpect(content().string(containsString("name=\"originVersionId\" value=\"9\"")));
    }

    @Test
    void shouldCreateTheListRememberingItsTemplate() throws Exception {
        ChecklistDTO created = new ChecklistDTO();
        created.setId(8L);
        when(checklistService.createFromTemplateContent(any(ChecklistImportDTO.class), eq(9L))).thenReturn(created);

        mockMvc.perform(post("/builder/list")
                        .param("code", "L1")
                        .param("name", "Lista")
                        .param("originVersionId", "9"))
                .andExpect(redirectedUrl("/checklists/8"));
    }
}
