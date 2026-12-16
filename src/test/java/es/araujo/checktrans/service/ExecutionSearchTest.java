package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.ChecklistExecutionPhase;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ExecutionFilterDTO;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ExecutionSearchTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChecklistExecutionService executionService;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Autowired
    private ChecklistExecutionRepository executionRepository;

    private Long filledId;

    @BeforeEach
    void createTwoExecutions() throws Exception {
        String json = """
                {"code":"LC-7","name":"Revisión de CAMIÓN",
                 "headers":[{"code":"M","label":"Matrícula","headerType":"TEXT"}],
                 "phases":[{"code":"F","name":"Cabina","items":[
                  {"code":"A","description":"Frenos","itemType":"TEXT"},
                  {"code":"B","description":"Limpieza","itemType":"SELECT","options":"Regular-Pésima"},
                  {"code":"C","description":"Luces","itemType":"YES_NO_NA"},
                  {"code":"D","description":"Lugar","itemType":"GPS"}]}]}
                """;
        mockMvc.perform(post("/api/checklists").header(ApiKeyFilter.HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8)
                        .content(json))
                .andExpect(status().isCreated());
        Long checklistId = checklistRepository.findAll().get(0).getId();
        ChecklistExecutionDTO filled = executionService.startNewExecution(checklistId);
        executionService.startNewExecution(checklistId);
        filledId = filled.getId();

        ChecklistExecution execution = executionRepository.findById(filledId).orElseThrow();
        execution.setStartDateTime(LocalDateTime.of(2026, 12, 10, 23, 59));
        execution.getPhases().get(0).getHeaders().get(0).setValue("1234 ABC");
        ChecklistExecutionPhase phase = execution.getPhases().get(1);
        phase.setInspectorName("Inés Pérez");
        phase.setObservations("Golpe en la puerta");
        phase.getItems().get(0).setValue("Desgaste al 50% en eje_2 1234 ABC");
        phase.getItems().get(1).setValue("Pésima");
        phase.getItems().get(2).setValue("NO");
        phase.getItems().get(2).setObservations("Piloto fundido!");
        phase.getItems().get(3).setValue("40.416775,-3.703790,12");
        executionRepository.saveAndFlush(execution);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1234 abc", " 34 A ", "desgaste", "pesima", "PÉSIMA", "FUNDIDO!", "puerta",
            "50%", "eje_2", "Pésima"})
    void shouldFindOnlyTheExecutionWhereTheTextWasWritten(String text) {
        Page<ChecklistExecutionDTO> found = search(text, null, null, null);

        assertEquals(List.of(filledId), found.map(ChecklistExecutionDTO::getId).getContent());
        assertEquals(1, found.getTotalElements());
    }

    @ParameterizedTest
    @ValueSource(strings = {"lc-7", "camion", "Camión", "", "  "})
    void shouldFindEveryExecutionOfTheListOrWithoutText(String text) {
        assertEquals(2, search(text, null, null, null).getTotalElements());
    }

    @ParameterizedTest
    @ValueSource(strings = {"1234ABC", "frenos", "40.416", "5% ", "eje%2", "ejex2", "%", "' or 1=1"})
    void shouldNotTreatWildcardsQuestionsOrLocationsAsMatches(String text) {
        long expected = "%".equals(text) ? 1 : 0;

        assertEquals(expected, search(text, null, null, null).getTotalElements());
    }

    @Test
    void shouldCombineTheTextWithInspectorAndStatus() {
        assertEquals(1, search("1234", "ines perez", ExecutionStatus.IN_PROGRESS, null).getTotalElements());
        assertEquals(0, search("1234", "Luis", null, null).getTotalElements());
        assertEquals(0, search("1234", null, ExecutionStatus.COMPLETED, null).getTotalElements());
        assertEquals(0, search(null, "_", null, null).getTotalElements());
    }

    @Test
    void shouldIncludeBothEndsOfTheDateRange() {
        LocalDate day = LocalDate.of(2026, 12, 10);

        assertEquals(1, between(day, day));
        assertEquals(1, between(null, day));
        assertEquals(2, between(day, null));
        assertEquals(0, between(null, day.minusDays(1)));
        assertEquals(0, between(day.plusDays(1), day));
    }

    @Test
    void shouldPaginateWithTheText() {
        ExecutionFilterDTO filter = new ExecutionFilterDTO("camion", null, null, null, null);

        Page<ChecklistExecutionDTO> page = executionService.search(filter, PageRequest.of(1, 1));

        assertEquals(1, page.getContent().size());
        assertEquals(2, page.getTotalPages());
    }

    private Page<ChecklistExecutionDTO> search(String text, String inspector, ExecutionStatus status, LocalDate from) {
        return executionService.search(new ExecutionFilterDTO(text, inspector, status, from, null),
                PageRequest.of(0, 10));
    }

    private long between(LocalDate from, LocalDate to) {
        return executionService.search(new ExecutionFilterDTO(null, null, null, from, to), PageRequest.of(0, 10))
                .getTotalElements();
    }
}
