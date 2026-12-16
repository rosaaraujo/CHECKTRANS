package es.araujo.checktrans.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import es.araujo.checktrans.dto.CharacteristicDTO;
import es.araujo.checktrans.dto.ElementDTO;
import es.araujo.checktrans.dto.ChecklistHeaderValueDTO;
import es.araujo.checktrans.dto.ChecklistItemDTO;
import es.araujo.checktrans.dto.ChecklistCreateDTO;
import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.exception.ChecklistInUseException;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.service.ChecklistService;
import es.araujo.checktrans.service.ChecklistTemplateService;
import es.araujo.checktrans.service.PdfLayoutChangeService;
import java.time.LocalDateTime;
import java.util.List;
import es.araujo.checktrans.dto.PhaseGroupDTO;
import es.araujo.checktrans.service.ChecklistExecutionService;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import java.util.Map;
import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.dto.ChecklistPhaseCreateDTO;
import es.araujo.checktrans.dto.ChecklistVersionDTO;
import es.araujo.checktrans.dto.ChecklistTemplateItemCreateDTO;
import es.araujo.checktrans.exception.TemplateContentException;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.assertFalse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

@WebMvcTest(ChecklistController.class)
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser(roles = "ADMIN")
class ChecklistControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChecklistService checklistService;

    @MockitoBean
    private PdfLayoutChangeService layoutChangeService;

    @MockitoBean
    private ChecklistTemplateService templateService;

    @MockitoBean
    private ChecklistExecutionService executionService;

    @Test
    void shouldShowListPage() throws Exception {
        Page<ChecklistDTO> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        when(checklistService.findAll(any(Pageable.class))).thenReturn(emptyPage);

        mockMvc.perform(get("/checklists"))
                .andExpect(status().isOk())
                .andExpect(view().name("checklist/list"))
                .andExpect(model().attributeExists("checklists"));
    }

    @Test
    void shouldPlacePaginationOutsideCardGrid() throws Exception {
        ChecklistDTO dto = new ChecklistDTO();
        dto.setId(1L);
        dto.setCode("CT-001");
        when(checklistService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(dto), PageRequest.of(0, 10), 25));

        String html = mockMvc.perform(get("/checklists"))
                .andReturn().getResponse().getContentAsString();

        String gridToPagination = html.substring(html.indexOf("class=\"row g-4\""), html.indexOf("class=\"pagination\""));
        int openedDivs = 1 + gridToPagination.split("<div", -1).length - 1;
        int closedDivs = gridToPagination.split("</div>", -1).length - 1;
        assertEquals(1, openedDivs - closedDivs);
    }

    @Test
    void shouldShowCreateForm() throws Exception {
        when(templateService.findActive()).thenReturn(List.of());

        mockMvc.perform(get("/checklists/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("checklist/form"))
                .andExpect(model().attributeExists("checklist"))
                .andExpect(content().string(containsString("Sin plantilla")));
    }

    @Test
    void shouldOfferOnlyActiveTemplates_whenCreatingChecklist() throws Exception {
        ChecklistTemplateDTO active = new ChecklistTemplateDTO();
        active.setId(1L);
        active.setActive(true);
        when(templateService.findActive()).thenReturn(List.of(active));

        mockMvc.perform(get("/checklists/new"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("templates", List.of(active)));
    }

    @Test
    void shouldRedirectWithError_whenCreatingFromInactiveTemplate() throws Exception {
        ChecklistTemplateDTO inactive = new ChecklistTemplateDTO();
        inactive.setId(2L);
        inactive.setActive(false);
        when(templateService.findById(2L)).thenReturn(inactive);

        mockMvc.perform(get("/checklists/from-template/2"))
                .andExpect(redirectedUrl("/templates/2"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void shouldShowDetailPage() throws Exception {
        ChecklistDTO dto = new ChecklistDTO();
        dto.setId(1L);
        dto.setCode("CT-001");

        when(checklistService.findById(1L)).thenReturn(dto);

        mockMvc.perform(get("/checklists/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("checklist/detail"))
                .andExpect(model().attributeExists("checklist"));
    }

    private ChecklistDTO checklistWithHeader() {
        ChecklistHeaderValueDTO header = new ChecklistHeaderValueDTO();
        header.setId(10L);
        header.setHeaderLabel("Caducidad");
        header.setHeaderType("DATE");
        header.setRequired(true);
        ChecklistDTO dto = new ChecklistDTO();
        dto.setId(1L);
        dto.setCode("CT-001");
        dto.setCreatedAt(LocalDateTime.now());
        dto.setUpdatedAt(LocalDateTime.now());
        dto.setHeaderValues(List.of(header));
        return dto;
    }

    @Test
    void shouldNotShowAResultForChecklistItems() throws Exception {
        ChecklistItemDTO item = new ChecklistItemDTO();
        item.setDescription("Revisar luces");
        item.setItemOrder(1);
        ChecklistDTO dto = checklistWithHeader();
        dto.setPhases(List.of(new PhaseGroupDTO(1, "Fase", List.of(item))));
        when(checklistService.findById(1L)).thenReturn(dto);
        when(templateService.findActive()).thenReturn(List.of());

        mockMvc.perform(get("/checklists/1"))
                .andExpect(content().string(containsString("Revisar luces")))
                .andExpect(content().string(not(containsString(">Resultado<"))))
                .andExpect(content().string(not(containsString("Pendiente"))));
    }

    @Test
    void shouldRequireAName_whenThereIsNoTemplate() throws Exception {
        when(templateService.findActive()).thenReturn(List.of());

        mockMvc.perform(post("/checklists")
                        .param("code", "CT-001")
                        .param("inspectorName", "Inspector 1")
                        .param("checkDate", "2024-01-15T10:00"))
                .andExpect(view().name("checklist/form"))
                .andExpect(model().attributeHasFieldErrors("checklist", "name"));
    }

    @Test
    void shouldShowPhasesAndItemOptions_inDetail() throws Exception {
        ChecklistItemDTO item = new ChecklistItemDTO();
        item.setDescription("Estado");
        item.setItemType("SELECT");
        item.setOptions("Bueno-Malo");
        ChecklistDTO dto = checklistWithHeader();
        dto.setPhases(List.of(new PhaseGroupDTO(1, "Cabina", List.of(item)),
                new PhaseGroupDTO(2, "Remolque", List.of())));
        when(checklistService.findById(1L)).thenReturn(dto);

        mockMvc.perform(get("/checklists/1"))
                .andExpect(content().string(containsString("Bueno-Malo")))
                .andExpect(content().string(containsString("Remolque")));
    }

    @Test
    void shouldShowHeadersAsDefinition_withoutStateOrInspector() throws Exception {
        when(checklistService.findById(1L)).thenReturn(checklistWithHeader());

        mockMvc.perform(get("/checklists/1"))
                .andExpect(content().string(containsString("Caducidad")))
                .andExpect(content().string(containsString("action=\"/executions/start/1\"")))
                .andExpect(content().string(not(containsString("Inspector"))))
                .andExpect(content().string(not(containsString("Cambiar Estado"))));
    }

    @Test
    void shouldShowTheLastExecutionOfEachList() throws Exception {
        ChecklistDTO executed = checklistWithHeader();
        ChecklistDTO pending = checklistWithHeader();
        pending.setId(2L);
        when(checklistService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(executed, pending), PageRequest.of(0, 10), 2));
        when(executionService.findLatestByChecklist(List.of(1L, 2L))).thenReturn(Map.of(1L, execution()));

        mockMvc.perform(get("/checklists"))
                .andExpect(content().string(containsString("APROBADA")))
                .andExpect(content().string(containsString("href=\"/executions/7\"")))
                .andExpect(content().string(containsString("Sin ejecutar")));
    }

    @Test
    @WithMockUser(roles = "INSPECTOR")
    void shouldOfferTheInspectorToRunEachListDirectly() throws Exception {
        when(checklistService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(checklistWithHeader()), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/checklists"))
                .andExpect(content().string(containsString("Listas disponibles")))
                .andExpect(content().string(containsString("action=\"/executions/start/1\"")))
                .andExpect(content().string(containsString(">Ejecutar</span>")))
                .andExpect(content().string(not(containsString("Cabeceras"))));
    }

    @Test
    @WithMockUser(roles = "INSPECTOR")
    void shouldOfferToContinueOrStartAgain_whenThereIsAnExecutionInProgress() throws Exception {
        when(checklistService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(checklistWithHeader()), PageRequest.of(0, 10), 1));
        ChecklistExecutionDTO running = execution();
        running.setStatus(ExecutionStatus.IN_PROGRESS);
        when(executionService.findInProgressByChecklist(List.of(1L))).thenReturn(Map.of(1L, running));

        mockMvc.perform(get("/checklists"))
                .andExpect(content().string(containsString(">Continuar</span>")))
                .andExpect(content().string(containsString("Nueva desde el inicio")))
                .andExpect(content().string(containsString("action=\"/executions/start/1?nueva=true\"")));
    }

    @Test
    void shouldShowTheExecutionsInTheDetail() throws Exception {
        when(checklistService.findById(1L)).thenReturn(checklistWithHeader());
        when(executionService.findByChecklist(1L)).thenReturn(List.of(execution()));

        mockMvc.perform(get("/checklists/1"))
                .andExpect(content().string(containsString("APROBADA")))
                .andExpect(content().string(containsString("href=\"/executions/7\"")));
    }

    private ChecklistExecutionDTO execution() {
        ChecklistExecutionDTO execution = new ChecklistExecutionDTO();
        execution.setId(7L);
        execution.setVersionNumber(1);
        execution.setStatus(ExecutionStatus.APPROVED);
        execution.setStartDateTime(LocalDateTime.now());
        return execution;
    }

    @Test
    void shouldShowTheEditorWithTheContentOfTheList() throws Exception {
        when(checklistService.findContent(1L)).thenReturn(editContent());

        mockMvc.perform(get("/checklists/1/edit"))
                .andExpect(content().string(containsString("data-confirm-required=\"true\"")))
                .andExpect(content().string(containsString("name=\"phases[0].items[0].code\"")))
                .andExpect(content().string(containsString("name=\"phases[0].elements[0].characteristics[0].type\"")))
                .andExpect(content().string(containsString("/js/template-editor.js")));
    }

    @Test
    void shouldShowTheErrorNextToTheField_whenSavingFails() throws Exception {
        when(checklistService.update(eq(1L), any(ChecklistEditDTO.class)))
                .thenThrow(new TemplateContentException(Map.of("phases[0].items[0].code", "Codigo repetido")));

        mockMvc.perform(post("/checklists/1/edit")
                        .param("code", "CT-001").param("name", "Lista")
                        .param("phases[0].code", "F1").param("phases[0].name", "Fase")
                        .param("phases[0].items[0].code", "I1").param("phases[0].items[0].description", "Luces")
                        .param("phases[0].items[0].itemType", "YES_NO_NA"))
                .andExpect(view().name("checklist/edit"))
                .andExpect(content().string(containsString("Codigo repetido")));
    }

    @Test
    void shouldShowTheHistoryAndAnOldVersion() throws Exception {
        ChecklistDTO checklist = checklistWithHeader();
        checklist.setVersionNumber(2);
        ChecklistVersionDTO version = new ChecklistVersionDTO();
        version.setVersionNumber(1);
        version.setCreatedAt(LocalDateTime.now());
        when(checklistService.findById(1L)).thenReturn(checklist);
        when(checklistService.findVersions(1L)).thenReturn(List.of(version));
        when(checklistService.findVersionContent(1L, 1)).thenReturn(editContent());

        mockMvc.perform(get("/checklists/1/versions"))
                .andExpect(content().string(containsString("href=\"/checklists/1/versions/1\"")));
        mockMvc.perform(get("/checklists/1/versions/1"))
                .andExpect(content().string(containsString("Solo lectura")))
                .andExpect(content().string(containsString("Peso")))
                .andExpect(content().string(containsString("Luces")));
    }

    @Test
    void shouldWarnAboutAnExecutionInProgressWithAnOlderVersion() throws Exception {
        ChecklistDTO checklist = checklistWithHeader();
        checklist.setVersionNumber(2);
        ChecklistExecutionDTO execution = execution();
        execution.setStatus(ExecutionStatus.IN_PROGRESS);
        when(checklistService.findById(1L)).thenReturn(checklist);
        when(executionService.findByChecklist(1L)).thenReturn(List.of(execution));

        mockMvc.perform(get("/checklists/1"))
                .andExpect(content().string(containsString("alert-warning")))
                .andExpect(content().string(containsString("href=\"/checklists/1/edit\"")));
    }

    private ChecklistEditDTO editContent() {
        ChecklistTemplateItemCreateDTO item = new ChecklistTemplateItemCreateDTO();
        item.setCode("I1");
        item.setDescription("Luces");
        item.setItemType("YES_NO_NA");
        ChecklistPhaseCreateDTO phase = new ChecklistPhaseCreateDTO();
        phase.setCode("F1");
        phase.setName("Fase");
        phase.getItems().add(item);
        ChecklistEditDTO content = new ChecklistEditDTO();
        content.setCode("CT-001");
        content.setName("Lista");
        CharacteristicDTO characteristic = new CharacteristicDTO();
        characteristic.setName("Peso");
        characteristic.setType("NUMBER");
        ElementDTO element = new ElementDTO();
        element.setName("Extintor");
        element.getCharacteristics().add(characteristic);
        phase.getElements().add(element);
        content.getPhases().add(phase);
        return content;
    }

    @Test
    void shouldOpenTheEditor_whenCreatingAListWithoutTemplate() throws Exception {
        ChecklistDTO created = new ChecklistDTO();
        created.setId(3L);
        when(checklistService.create(any(ChecklistCreateDTO.class))).thenReturn(created);

        mockMvc.perform(post("/checklists").param("code", "CT-003").param("name", "En blanco"))
                .andExpect(redirectedUrl("/checklists/3/edit"));
    }

    @Test
    void shouldSaveAnItemAsOptional_whenItsCheckboxIsNotSent() throws Exception {
        ArgumentCaptor<ChecklistEditDTO> saved = ArgumentCaptor.forClass(ChecklistEditDTO.class);

        mockMvc.perform(post("/checklists/1/edit")
                .param("code", "CT-001").param("name", "Lista")
                .param("phases[0].code", "F1").param("phases[0].name", "Fase")
                .param("phases[0].items[0].code", "I1").param("phases[0].items[0].description", "Luces")
                .param("phases[0].items[0].itemType", "YES_NO_NA"));

        verify(checklistService).update(eq(1L), saved.capture());
        assertFalse(saved.getValue().getPhases().get(0).getItems().get(0).getRequired());
    }

    @Test
    void shouldRedirectAfterDelete() throws Exception {
        doNothing().when(checklistService).delete(1L);

        mockMvc.perform(post("/checklists/1/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/checklists"));
    }

    @Test
    void shouldRedirectToDetailWithError_whenDeletingChecklistWithExecutions() throws Exception {
        doThrow(new ChecklistInUseException()).when(checklistService).delete(1L);

        mockMvc.perform(post("/checklists/1/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/checklists/1"))
                .andExpect(flash().attribute("error", "No se puede eliminar la lista porque tiene ejecuciones asociadas"));
    }

    @Test
    void shouldReturnFormOnDuplicateCodeOnCreate() throws Exception {
        when(templateService.findActive()).thenReturn(List.of());
        when(checklistService.create(any(ChecklistCreateDTO.class)))
                .thenThrow(new DuplicateCodeException("Checklist", "CT-001"));

        mockMvc.perform(post("/checklists")
                        .param("code", "CT-001")
                        .param("name", "Lista")
                        .param("inspectorName", "Inspector 1")
                        .param("checkDate", "2024-01-15T10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("checklist/form"))
                .andExpect(model().attributeExists("templates"));
    }

    @Test
    void shouldReturnFormOnDuplicateCodeOnCreateWithTemplate() throws Exception {
        ChecklistTemplateDTO template = new ChecklistTemplateDTO();
        template.setId(1L);
        template.setCode("TPL-001");
        template.setName("Template 1");
        when(templateService.findActive()).thenReturn(List.of(template));
        when(templateService.findById(1L)).thenReturn(template);
        when(checklistService.create(any(ChecklistCreateDTO.class)))
                .thenThrow(new DuplicateCodeException("Checklist", "CT-001"));

        mockMvc.perform(post("/checklists")
                        .param("code", "CT-001")
                        .param("inspectorName", "Inspector 1")
                        .param("checkDate", "2024-01-15T10:00")
                        .param("templateId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("checklist/form"))
                .andExpect(model().attributeExists("templates"))
                .andExpect(model().attributeExists("selectedTemplate"))
                .andExpect(model().attribute("selectedTemplate", template));
    }

}
