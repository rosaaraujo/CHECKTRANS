package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import es.araujo.checktrans.domain.CharacteristicDefinition;
import es.araujo.checktrans.domain.ElementResult;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ChecklistExecutionItemDTO;
import es.araujo.checktrans.dto.ChecklistExecutionPhaseDTO;
import es.araujo.checktrans.dto.ExecutionFilterDTO;
import es.araujo.checktrans.dto.ExecutionSaveDTO;
import es.araujo.checktrans.exception.ExecutionClosedException;
import es.araujo.checktrans.exception.InspectionRejectedException;
import es.araujo.checktrans.service.ChecklistExecutionService;
import es.araujo.checktrans.service.ExecutionExcelService;
import es.araujo.checktrans.service.ExecutionPdfService;
import es.araujo.checktrans.service.PdfLayoutService;
import es.araujo.checktrans.service.UserService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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
import org.springframework.security.test.context.support.WithMockUser;

@WebMvcTest(ChecklistExecutionController.class)
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser(roles = "ADMIN")
class ChecklistExecutionControllerTest {

    private static final String INSPECTION_URL = "/executions/1/inspections/20";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChecklistExecutionService executionService;

    @MockitoBean
    private ExecutionExcelService excelService;

    @MockitoBean
    private ExecutionPdfService pdfService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private PdfLayoutService layoutService;

    @Test
    void shouldShowListPage() throws Exception {
        Page<ChecklistExecutionDTO> page = new PageImpl<>(List.of(execution()), PageRequest.of(0, 10), 1);
        when(executionService.search(any(), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/executions"))
                .andExpect(status().isOk())
                .andExpect(view().name("execution/list"))
                .andExpect(content().string(containsString("href=\"/executions/1/pdf\"")))
                .andExpect(content().string(containsString("I-02 - Remolque")))
                .andExpect(content().string(not(containsString("/pdf/advanced"))));
    }

    @Test
    void shouldKeepAllTheFiltersInThePagination() throws Exception {
        ExecutionFilterDTO filter = new ExecutionFilterDTO("1234 ABC", "Luis", ExecutionStatus.IN_PROGRESS,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 16), 7L);
        Page<ChecklistExecutionDTO> page = new PageImpl<>(List.of(execution()), PageRequest.of(0, 10), 25);
        when(executionService.search(eq(filter), any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/executions").param("text", "1234 ABC").param("inspector", "Luis")
                        .param("status", "IN_PROGRESS").param("from", "2026-12-01").param("to", "2026-12-16")
                        .param("checklistId", "7"))
                .andExpect(content().string(containsString("value=\"1234 ABC\"")))
                .andExpect(content().string(containsString("value=\"2026-12-01\"")))
                .andExpect(content().string(containsString("1 de 2")))
                .andExpect(content().string(containsString(
                        "/executions?text=1234%20ABC&amp;inspector=Luis&amp;status=IN_PROGRESS"
                                + "&amp;from=2026-12-01&amp;to=2026-12-16&amp;checklistId=7&amp;page=1")));
    }

    @Test
    void shouldExplainWhyNothingIsFound() throws Exception {
        when(executionService.search(any(), any(Pageable.class))).thenReturn(Page.empty());

        mockMvc.perform(get("/executions").param("text", "nada").param("from", "").param("status", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ninguna ejecuci\u00f3n coincide")));
        mockMvc.perform(get("/executions").param("from", "2026-12-16").param("to", "2026-12-01"))
                .andExpect(content().string(containsString("es posterior a")));
    }

    @Test
    void shouldRejectAnInvalidDate() throws Exception {
        mockMvc.perform(get("/executions").param("from", "ayer"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldSummariseTheInspectionsInTheDetail() throws Exception {
        when(executionService.findById(1L)).thenReturn(execution());

        mockMvc.perform(get("/executions/1"))
                .andExpect(content().string(containsString("href=\"#inspection-20\"")))
                .andExpect(content().string(containsString("id=\"inspection-20\"")));
    }

    @Test
    void shouldAskHowManyElementsThereAre_andShowTheirCharacteristics() throws Exception {
        ChecklistExecutionDTO execution = execution();
        List<CharacteristicDefinition> characteristics =
                List.of(new CharacteristicDefinition("Estado", "SELECT", "Bueno-Malo", true));
        ChecklistExecutionPhaseDTO current = execution.getPhases().stream()
                .filter(phase -> phase.getId().equals(execution.getCurrentInspectionId()))
                .findFirst().orElseThrow();
        current.setElements(List.of(
                new ElementResult("Extintor", characteristics, null, List.of()),
                new ElementResult("Rueda", characteristics, 2, List.of(List.of("Malo"), List.of("Bueno")))));
        when(executionService.findById(1L)).thenReturn(execution);

        mockMvc.perform(get("/executions/1"))
                .andExpect(content().string(containsString("name=\"elements[0].quantity\"")))
                .andExpect(content().string(containsString("name=\"elements[1].values[1][0]\"")))
                .andExpect(content().string(containsString("name=\"elements[0].values[UNIT][0]\"")))
                .andExpect(content().string(containsString("countPending")));
    }

    @Test
    void shouldOnlyLetTheCurrentInspectionBeEdited() throws Exception {
        when(executionService.findById(1L)).thenReturn(execution());

        mockMvc.perform(get("/executions/1"))
                .andExpect(view().name("execution/detail"))
                .andExpect(content().string(containsString("action=\"/executions/1/inspections/20/save\"")))
                .andExpect(content().string(containsString("name=\"items[200].value\"")))
                .andExpect(content().string(containsString("<option value=\"Regular\"")))
                .andExpect(content().string(not(containsString("items[100].value"))))
                .andExpect(content().string(containsString("action=\"/executions/1/reopen\"")))
                .andExpect(content().string(not(containsString("Aprobar"))));
    }

    @Test
    @WithMockUser(username = "insp", roles = "INSPECTOR")
    void shouldShowTheInspectorTheirNameReadOnly() throws Exception {
        ChecklistExecutionDTO execution = execution();
        execution.getPhases().get(1).setInspectorName("Otra persona");
        when(executionService.findById(1L)).thenReturn(execution);
        when(userService.findFullName("insp")).thenReturn("Ines Perez");

        mockMvc.perform(get("/executions/1"))
                .andExpect(content().string(containsString("value=\"Ines Perez\"")))
                .andExpect(content().string(containsString("readonly=\"readonly\"")))
                .andExpect(content().string(not(containsString("value=\"Otra persona\""))));
    }

    @Test
    void shouldOfferTheAdminTheirNameAndLetThemChangeIt() throws Exception {
        when(executionService.findById(1L)).thenReturn(execution());
        when(userService.findFullName("user")).thenReturn("Julia Admin");

        mockMvc.perform(get("/executions/1"))
                .andExpect(content().string(containsString("value=\"Julia Admin\"")))
                .andExpect(content().string(not(containsString("readonly=\"readonly\""))));
    }

    @Test
    void shouldKeepTheSavedInspectorForTheAdmin() throws Exception {
        ChecklistExecutionDTO execution = execution();
        execution.getPhases().get(1).setInspectorName("Otra persona");
        when(executionService.findById(1L)).thenReturn(execution);
        when(userService.findFullName("user")).thenReturn("Julia Admin");

        mockMvc.perform(get("/executions/1"))
                .andExpect(content().string(containsString("value=\"Otra persona\"")))
                .andExpect(content().string(not(containsString("value=\"Julia Admin\""))));
    }

    @Test
    void shouldMarkTheCurrentInspectionForSmallScreens() throws Exception {
        when(executionService.findById(1L)).thenReturn(execution());

        mockMvc.perform(get("/executions/1"))
                .andExpect(content().string(containsString("data-current=\"true\"")))
                .andExpect(content().string(containsString("data-bs-target=\"#inspectionSummary\"")))
                .andExpect(content().string(containsString("execution-actions")))
                .andExpect(content().string(containsString("data-notes")))
                .andExpect(content().string(containsString("name=\"items[200].observations\"")));
    }

    @Test
    void shouldOfferApproval_whenExecutionIsCompleted() throws Exception {
        ChecklistExecutionDTO execution = execution();
        execution.setStatus(ExecutionStatus.COMPLETED);
        execution.setCurrentInspectionId(null);
        execution.setPhases(List.of(execution.getPhases().get(0)));
        when(executionService.findById(1L)).thenReturn(execution);

        mockMvc.perform(get("/executions/1"))
                .andExpect(content().string(containsString("Aprobar")))
                .andExpect(content().string(containsString("Rechazar")))
                .andExpect(content().string(not(containsString("name=\"inspectorName\""))));
    }

    @Test
    void shouldRedirectAfterStart() throws Exception {
        when(executionService.startExecution(1L)).thenReturn(execution());

        mockMvc.perform(post("/executions/start/1"))
                .andExpect(redirectedUrl("/executions/1"));
    }

    @Test
    void shouldStartANewExecutionWhenAsked() throws Exception {
        when(executionService.startNewExecution(1L)).thenReturn(execution());

        mockMvc.perform(post("/executions/start/1").param("nueva", "true"))
                .andExpect(redirectedUrl("/executions/1"));

        verify(executionService, never()).startExecution(1L);
    }

    @Test
    void shouldReturnToTheList_whenItCannotBeStarted() throws Exception {
        when(executionService.startExecution(1L)).thenThrow(new InspectionRejectedException("Sin contenido"));

        mockMvc.perform(post("/executions/start/1"))
                .andExpect(redirectedUrl("/checklists/1"))
                .andExpect(flash().attribute("error", "Sin contenido"));
    }

    @Test
    void shouldBindTheInspectionForm() throws Exception {
        ArgumentCaptor<ExecutionSaveDTO> captor = ArgumentCaptor.forClass(ExecutionSaveDTO.class);

        mockMvc.perform(post(INSPECTION_URL + "/save")
                        .param("inspectorName", "Ana")
                        .param("inspectionDate", "2026-12-13T10:30")
                        .param("headers[7]", "1234-ABC")
                        .param("items[1000].value", "NO")
                        .param("items[1000].observations", "Rota"))
                .andExpect(redirectedUrl("/executions/1"));

        verify(executionService).saveInspection(eq(1L), eq(20L), captor.capture());
        ExecutionSaveDTO saved = captor.getValue();
        assertEquals("Ana", saved.getInspectorName());
        assertEquals(LocalDateTime.of(2026, 12, 13, 10, 30), saved.getInspectionDate());
        assertEquals("1234-ABC", saved.getHeaders().get(7L));
        assertEquals("NO", saved.getItems().get(1000L).getValue());
        assertEquals("Rota", saved.getItems().get(1000L).getObservations());
    }

    @Test
    @WithMockUser(username = "insp", roles = "INSPECTOR")
    void shouldSaveWithTheNameOfTheConnectedInspector() throws Exception {
        when(userService.findFullName("insp")).thenReturn("Ines Perez");
        ArgumentCaptor<ExecutionSaveDTO> captor = ArgumentCaptor.forClass(ExecutionSaveDTO.class);

        mockMvc.perform(post(INSPECTION_URL + "/save").param("inspectorName", "Otra persona"));

        verify(executionService).saveInspection(eq(1L), eq(20L), captor.capture());
        assertEquals("Ines Perez", captor.getValue().getInspectorName());
    }

    @Test
    @WithMockUser(username = "insp", roles = "INSPECTOR")
    void shouldCompleteWithTheNameOfTheConnectedInspector() throws Exception {
        when(userService.findFullName("insp")).thenReturn("Ines Perez");
        ArgumentCaptor<ExecutionSaveDTO> captor = ArgumentCaptor.forClass(ExecutionSaveDTO.class);

        mockMvc.perform(post(INSPECTION_URL + "/complete"));

        verify(executionService).saveInspection(eq(1L), eq(20L), captor.capture());
        assertEquals("Ines Perez", captor.getValue().getInspectorName());
    }

    @Test
    void shouldSaveBeforeCompleting() throws Exception {
        mockMvc.perform(post(INSPECTION_URL + "/complete"))
                .andExpect(redirectedUrl("/executions/1"))
                .andExpect(flash().attributeExists("success"));

        verify(executionService).saveInspection(eq(1L), eq(20L), any(ExecutionSaveDTO.class));
        verify(executionService).completeInspection(1L, 20L);
    }

    @Test
    void shouldNotComplete_whenSavingIsRejected() throws Exception {
        when(executionService.saveInspection(eq(1L), eq(20L), any(ExecutionSaveDTO.class)))
                .thenThrow(new ExecutionClosedException());

        mockMvc.perform(post(INSPECTION_URL + "/complete"))
                .andExpect(flash().attributeExists("error"));

        verify(executionService, never()).completeInspection(1L, 20L);
    }

    @Test
    void shouldShowTheError_whenReopeningIsRejected() throws Exception {
        doThrow(new InspectionRejectedException("No se puede")).when(executionService).reopen(1L);

        mockMvc.perform(post("/executions/1/reopen"))
                .andExpect(redirectedUrl("/executions/1"))
                .andExpect(flash().attribute("error", "No se puede"));
    }

    @Test
    void shouldApproveExecution() throws Exception {
        mockMvc.perform(post("/executions/1/status").param("status", "APPROVED"))
                .andExpect(redirectedUrl("/executions/1"));

        verify(executionService).updateStatus(1L, ExecutionStatus.APPROVED);
    }

    private ChecklistExecutionDTO execution() {
        ChecklistExecutionPhaseDTO completed = inspection(10L, "I-01", "Cabina", 100L);
        completed.setInspectorName("Luis");
        completed.setInspectionDate(LocalDateTime.now());
        completed.setCompletedAt(LocalDateTime.now());
        ChecklistExecutionPhaseDTO current = inspection(20L, "I-02", "Remolque", 200L);
        ChecklistExecutionDTO dto = new ChecklistExecutionDTO();
        dto.setId(1L);
        dto.setChecklistId(1L);
        dto.setChecklistCode("CT-001");
        dto.setStartDateTime(LocalDateTime.now());
        dto.setStatus(ExecutionStatus.IN_PROGRESS);
        dto.setPhases(List.of(completed, current));
        dto.setCurrentInspectionId(20L);
        dto.setReopenableInspectionId(10L);
        return dto;
    }

    private ChecklistExecutionPhaseDTO inspection(Long id, String code, String name, Long itemId) {
        ChecklistExecutionItemDTO item = new ChecklistExecutionItemDTO();
        item.setId(itemId);
        item.setDescription("Estado");
        item.setItemType("SELECT");
        item.setOptions("Bueno-Regular-Malo");
        ChecklistExecutionPhaseDTO inspection = new ChecklistExecutionPhaseDTO();
        inspection.setId(id);
        inspection.setCode(code);
        inspection.setName(name);
        inspection.setHeaders(List.of());
        inspection.setItems(List.of(item));
        return inspection;
    }
}
