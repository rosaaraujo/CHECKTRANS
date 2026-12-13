package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import es.araujo.checktrans.dto.ChecklistHeaderValueDTO;
import es.araujo.checktrans.dto.ChecklistItemDTO;
import es.araujo.checktrans.dto.ChecklistCreateDTO;
import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.exception.ChecklistInUseException;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.service.ChecklistService;
import es.araujo.checktrans.service.ChecklistTemplateService;
import java.time.LocalDateTime;
import java.util.List;
import es.araujo.checktrans.dto.PhaseGroupDTO;
import es.araujo.checktrans.service.ChecklistExecutionService;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ChecklistController.class)
class ChecklistControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChecklistService checklistService;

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
                .andExpect(content().string(containsString("/js/checklist-form.js")));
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
        mockMvc.perform(post("/checklists").param("items[0].description", "Revisar luces"))
                .andExpect(content().string(containsString("items[0].description")))
                .andExpect(content().string(not(containsString("isPass"))));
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
