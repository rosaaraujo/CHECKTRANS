package es.araujo.checktrans.service;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.ChecklistExecutionPhase;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.AnswerTotalsDTO;
import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.dto.DashboardDTO;
import es.araujo.checktrans.dto.DashboardFilterDTO;
import es.araujo.checktrans.dto.ExecutionFilterDTO;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DashboardServiceTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    private static final LocalDate DAY = LocalDate.of(2026, 3, 10);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private ChecklistExecutionService executionService;

    @Autowired
    private ChecklistService checklistService;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Autowired
    private ChecklistExecutionRepository executionRepository;

    @Autowired
    private EntityManager entityManager;

    private Long truck;

    private Long van;

    @BeforeEach
    void createLists() throws Exception {
        truck = create("""
                {"code":"CAM","name":"Camión","headers":[{"code":"M","label":"Matrícula","headerType":"TEXT"}],
                 "phases":[{"code":"CAB","name":"Cabina","items":[
                  {"code":"A","description":"Cinturones","itemType":"YES_NO_NA"},
                  {"code":"B","description":"Luces","itemType":"YES_NO_NA"},
                  {"code":"T","description":"Notas","itemType":"TEXT"}]},
                  {"code":"REM","name":"Remolque","items":[
                  {"code":"A","description":"Puertas","itemType":"YES_NO_NA"}]}]}
                """);
        van = create("""
                {"code":"FUR","name":"Furgoneta","phases":[{"code":"INT","name":"Interior","items":[
                  {"code":"A","description":"Asientos","itemType":"YES_NO_NA"}]}]}
                """);
    }

    @Test
    void shouldAddUpTheExecutionsAndAnswersOfThePeriod() {
        run(truck, DAY.atStartOfDay(), ExecutionStatus.APPROVED, "Inés", "NO,SI,NO", "Luis", "NA");
        run(truck, DAY.atTime(23, 59), ExecutionStatus.COMPLETED, "INES ", "NO,SI,", "Luis", "SI");
        run(van, DAY.atTime(12, 0), ExecutionStatus.REJECTED, "Luis", "SI");
        run(van, DAY.atTime(13, 0), ExecutionStatus.IN_PROGRESS, "Luis", "");
        run(van, DAY.minusDays(1).atTime(23, 59), ExecutionStatus.COMPLETED, "Luis", "NO");
        run(van, DAY.plusDays(1).atStartOfDay(), ExecutionStatus.COMPLETED, "Luis", "NO");

        DashboardDTO data = find(DAY, DAY, null, null);

        assertEquals(new DashboardDTO.Totals(4, 1, 1, 1, 1, 2), data.totals());
        assertEquals("50\u00a0%", data.totals().failureRate());
        assertEquals(new AnswerTotalsDTO(4, 2, 1), data.answers());
        assertEquals("66,7\u00a0%", data.answers().conformity());
        assertEquals(List.of("CAM", "FUR"), data.lists().stream().map(DashboardDTO.ListRow::code).toList());
        assertEquals(new AnswerTotalsDTO(3, 2, 1), data.lists().get(0).answers());
        assertEquals(1, data.failedItems().size());
        assertEquals("Cinturones", data.failedItems().get(0).description());
        assertEquals("100\u00a0%", data.failedItems().get(0).rate());
        assertEquals(List.of(new DashboardDTO.InspectorRow("Luis", 3, 0), new DashboardDTO.InspectorRow("Inés", 2, 2)),
                data.inspectors());
        assertEquals(List.of(new DashboardDTO.Bucket("10/03", "10/03/2026", true, 2, 2)), data.chart().buckets());
    }

    @Test
    void shouldFilterByListAndInspectorCountingOnlyTheirAnswers() {
        run(truck, DAY.atTime(9, 0), ExecutionStatus.COMPLETED, "Inés", "NO,SI,", "Luis", "SI");
        run(van, DAY.atTime(9, 0), ExecutionStatus.COMPLETED, "Luis", "NO");

        DashboardDTO luis = find(DAY, DAY, null, "LUIS");
        DashboardDTO luisInTruck = find(DAY, DAY, truck, "luis");

        assertEquals(2, luis.totals().executions());
        assertEquals(1, luis.totals().withFailures());
        assertEquals(new AnswerTotalsDTO(1, 1, 0), luis.answers());
        assertEquals(new AnswerTotalsDTO(1, 0, 0), luisInTruck.answers());
        assertEquals("100\u00a0%", luisInTruck.answers().conformity());
        assertEquals(1, luisInTruck.inspectors().size());
        assertEquals(0, find(DAY, DAY, null, "Marta").totals().executions());
    }

    @Test
    void shouldJoinTheSameItemOfTwoVersionsEvenIfItsPhaseMoves() {
        run(truck, DAY.atTime(9, 0), ExecutionStatus.COMPLETED, "Inés", "NO,SI,", "Luis", "SI");
        ChecklistEditDTO edited = checklistService.findContent(truck);
        edited.getPhases().get(0).getItems().get(0).setDescription("Cinturones y anclajes");
        edited.getPhases().add(edited.getPhases().remove(0));
        checklistService.update(truck, edited);
        entityManager.flush();
        entityManager.clear();
        run(truck, DAY.atTime(10, 0), ExecutionStatus.COMPLETED, "Luis", "SI", "Inés", "NO,SI,");

        List<DashboardDTO.FailedItem> failed = find(DAY, DAY, null, null).failedItems();

        assertEquals(1, failed.size());
        assertEquals(2, failed.get(0).failures());
        assertEquals("Cinturones y anclajes", failed.get(0).description());
    }

    @Test
    void shouldShowTheOldestOpenExecutionsWhateverThePeriod() {
        Long recent = run(van, LocalDateTime.now(), ExecutionStatus.IN_PROGRESS, "Luis", "");
        Long old = run(truck, LocalDate.now().minusDays(400).atTime(8, 0), ExecutionStatus.IN_PROGRESS, "Inés", ",,", "", "");

        List<DashboardDTO.OpenRow> open = find(LocalDate.now(), LocalDate.now(), null, null).open();

        assertEquals(List.of(old, recent), open.stream().map(DashboardDTO.OpenRow::id).toList());
        assertEquals(400, open.get(0).days());
        assertEquals(0, open.get(1).days());
    }

    @Test
    void shouldGroupTheChartByTheLengthOfThePeriod() {
        run(van, DAY.atTime(9, 0), ExecutionStatus.COMPLETED, "Luis", "SI");

        assertEquals(30, find(DAY.minusDays(29), DAY, null, null).chart().buckets().size());
        assertEquals("Semana del 09/03/2026", last(find(DAY.minusDays(60), DAY, null, null)).fullLabel());
        assertEquals("marzo de 2026", last(find(DAY.minusDays(300), DAY, null, null)).fullLabel());
        assertEquals(List.of(new DashboardDTO.Bucket("2026", "2026", true, 1, 0)),
                find(LocalDate.of(1900, 1, 1), LocalDate.of(9999, 12, 31), null, null).chart().buckets());
        assertEquals(List.of(4, 3, 2, 1, 0), find(DAY, DAY, null, null).chart().ticks());
    }

    @Test
    void shouldNeverRoundAPartialPercentageToTheLimits() {
        assertEquals("-", AnswerTotalsDTO.percentage(0, 0));
        assertEquals("0\u00a0%", AnswerTotalsDTO.percentage(0, 5));
        assertEquals("0,1\u00a0%", AnswerTotalsDTO.percentage(1, 100000));
        assertEquals("99,9\u00a0%", AnswerTotalsDTO.percentage(99999, 100000));
        assertEquals("33,3\u00a0%", AnswerTotalsDTO.percentage(1, 3));
    }

    @Test
    void shouldShowThePageWithDataEmptyOrWithTheDatesInverted() throws Exception {
        run(truck, LocalDateTime.now(), ExecutionStatus.COMPLETED, "Inés", "NO,SI,", "Luis", "SI");

        mockMvc.perform(get("/dashboard").with(user("c").roles("VIEWER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cinturones")))
                .andExpect(content().string(containsString("66,7\u00a0%")))
                .andExpect(content().string(containsString("from=" + LocalDate.now().minusDays(29))));
        mockMvc.perform(get("/dashboard").param("from", "2020-01-01").param("to", "2020-01-31")
                        .with(user("a").roles("ADMIN")))
                .andExpect(content().string(containsString("No hay ejecuciones en este periodo")));
        mockMvc.perform(get("/dashboard").param("from", "2026-02-01").param("to", "2026-01-01")
                        .with(user("a").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("es posterior a")));
    }

    @Test
    void shouldFilterTheHistoryByListToMatchTheFigures() {
        run(truck, DAY.atTime(9, 0), ExecutionStatus.COMPLETED, "Inés", "NO,SI,", "Luis", "SI");
        run(van, DAY.atTime(9, 0), ExecutionStatus.COMPLETED, "Luis", "NO");

        var page = executionService.search(new ExecutionFilterDTO(null, null, null, null, null, van),
                PageRequest.of(0, 10));

        assertEquals(1, page.getTotalElements());
        assertTrue(page.getContent().stream().allMatch(execution -> execution.getChecklistId().equals(van)));
    }

    private static DashboardDTO.Bucket last(DashboardDTO data) {
        return data.chart().buckets().get(data.chart().buckets().size() - 1);
    }

    private DashboardDTO find(LocalDate from, LocalDate to, Long checklistId, String inspector) {
        return dashboardService.find(DashboardFilterDTO.of(from, to, checklistId, inspector));
    }

    private Long run(Long checklistId, LocalDateTime start, ExecutionStatus status, String... inspectorsAndAnswers) {
        Long id = executionService.startNewExecution(checklistId).getId();
        ChecklistExecution execution = executionRepository.findById(id).orElseThrow();
        execution.setStartDateTime(start);
        execution.setStatus(status);
        List<ChecklistExecutionPhase> phases = execution.getPhases().stream()
                .filter(phase -> phase.getPhaseOrder() > 0).toList();
        for (int i = 0; i < phases.size(); i++) {
            ChecklistExecutionPhase phase = phases.get(i);
            String inspector = inspectorsAndAnswers[2 * i];
            String[] answers = inspectorsAndAnswers[2 * i + 1].split(",", -1);
            phase.setInspectorName(inspector.isEmpty() ? null : inspector);
            if (status != ExecutionStatus.IN_PROGRESS) {
                phase.setCompletedAt(start);
            }
            for (int j = 0; j < answers.length; j++) {
                phase.getItems().get(j).setValue(answers[j].isEmpty() ? null : answers[j]);
            }
        }
        executionRepository.saveAndFlush(execution);
        return id;
    }

    private Long create(String json) throws Exception {
        mockMvc.perform(post("/api/checklists").header(ApiKeyFilter.HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8)
                        .content(json))
                .andExpect(status().isCreated());
        return checklistRepository.findAll().stream().mapToLong(c -> c.getId()).max().orElseThrow();
    }
}
