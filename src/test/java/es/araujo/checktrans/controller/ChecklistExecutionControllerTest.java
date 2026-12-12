package es.araujo.checktrans.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ExecutionSaveDTO;
import es.araujo.checktrans.exception.ExecutionClosedException;
import es.araujo.checktrans.exception.RequiredItemsPendingException;
import es.araujo.checktrans.service.ChecklistExecutionService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ChecklistExecutionController.class)
class ChecklistExecutionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChecklistExecutionService executionService;

    @Test
    void shouldShowListPage() throws Exception {
        Page<ChecklistExecutionDTO> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        when(executionService.findAll(any(Pageable.class))).thenReturn(emptyPage);

        mockMvc.perform(get("/executions"))
                .andExpect(status().isOk())
                .andExpect(view().name("execution/list"))
                .andExpect(model().attributeExists("executions"));
    }

    @Test
    void shouldShowExecutePageForInProgress() throws Exception {
        ChecklistExecutionDTO dto = new ChecklistExecutionDTO();
        dto.setId(1L);
        dto.setChecklistId(1L);
        dto.setChecklistCode("CT-001");
        dto.setChecklistInspectorName("Inspector 1");
        dto.setStartDateTime(LocalDateTime.now());
        dto.setStatus(ExecutionStatus.IN_PROGRESS);

        when(executionService.findById(1L)).thenReturn(dto);

        mockMvc.perform(get("/executions/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("execution/execute"))
                .andExpect(model().attributeExists("execution"))
                .andExpect(content().string(containsString("updateSummary")));
    }

    @Test
    void shouldShowDetailPageForCompleted() throws Exception {
        ChecklistExecutionDTO dto = new ChecklistExecutionDTO();
        dto.setId(1L);
        dto.setChecklistId(1L);
        dto.setChecklistCode("CT-001");
        dto.setChecklistInspectorName("Inspector 1");
        dto.setStartDateTime(LocalDateTime.now());
        dto.setEndDateTime(LocalDateTime.now());
        dto.setStatus(ExecutionStatus.COMPLETED);

        when(executionService.findById(1L)).thenReturn(dto);

        mockMvc.perform(get("/executions/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("execution/detail"))
                .andExpect(model().attributeExists("execution"))
                .andExpect(content().string(containsString("detailPending")))
                .andExpect(content().string(not(containsString(":has("))));
    }

    @Test
    void shouldRedirectAfterStart() throws Exception {
        ChecklistExecutionDTO dto = new ChecklistExecutionDTO();
        dto.setId(1L);

        when(executionService.startExecution(1L)).thenReturn(dto);

        mockMvc.perform(post("/executions/start/1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/executions/1"));
    }

    @Test
    void shouldRedirectAfterSave() throws Exception {
        ChecklistExecutionDTO dto = new ChecklistExecutionDTO();
        dto.setId(1L);

        when(executionService.saveItems(any(Long.class), any())).thenReturn(dto);

        mockMvc.perform(post("/executions/1/save"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/executions/1"));
    }

    @Test
    void shouldBindValuesById_whenIdsExceedListLimit() throws Exception {
        ArgumentCaptor<ExecutionSaveDTO> captor = ArgumentCaptor.forClass(ExecutionSaveDTO.class);

        mockMvc.perform(post("/executions/1/save")
                        .param("items[5].value", "SI")
                        .param("items[1000].value", "NO")
                        .param("items[1000].observations", "Rota")
                        .param("phaseObservations[700]", "Fase revisada"))
                .andExpect(status().is3xxRedirection());

        verify(executionService).saveItems(eq(1L), captor.capture());
        ExecutionSaveDTO saved = captor.getValue();
        assertEquals("SI", saved.getItems().get(5L).getValue());
        assertEquals("NO", saved.getItems().get(1000L).getValue());
        assertEquals("Rota", saved.getItems().get(1000L).getObservations());
        assertEquals("Fase revisada", saved.getPhaseObservations().get(700L));
    }

    @Test
    void shouldRedirectWithError_whenExecutionIsClosed() throws Exception {
        when(executionService.saveItems(eq(1L), any(ExecutionSaveDTO.class))).thenThrow(new ExecutionClosedException());

        for (String action : new String[] {"save", "complete"}) {
            mockMvc.perform(post("/executions/1/" + action))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/executions/1"))
                    .andExpect(flash().attribute("error", "La ejecuci\u00f3n ya est\u00e1 completada y no se puede modificar"));
        }
    }

    @Test
    void shouldRedirectWithError_whenRequiredItemsArePending() throws Exception {
        when(executionService.complete(1L)).thenThrow(new RequiredItemsPendingException(List.of("Permiso")));

        mockMvc.perform(post("/executions/1/complete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/executions/1"))
                .andExpect(flash().attribute("error", "Faltan elementos obligatorios por responder: Permiso"));
    }

    @Test
    void shouldRedirectAfterComplete() throws Exception {
        ChecklistExecutionDTO dto = new ChecklistExecutionDTO();
        dto.setId(1L);

        when(executionService.saveItems(any(Long.class), any())).thenReturn(dto);
        when(executionService.complete(1L)).thenReturn(dto);

        mockMvc.perform(post("/executions/1/complete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/executions/1"));
    }
}
