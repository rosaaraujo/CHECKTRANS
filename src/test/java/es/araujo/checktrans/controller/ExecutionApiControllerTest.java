package es.araujo.checktrans.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.service.ChecklistExecutionService;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import es.araujo.checktrans.config.ApiKeyFilter;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ExecutionApiControllerTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    private static final String HEADERS = """
            {"MAT":"1234ABC","KM":"1500","FEC":"2026-12-14","TUR":"Tarde"}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Autowired
    private ChecklistExecutionRepository executionRepository;

    @Autowired
    private ChecklistExecutionService executionService;

    private Long checklistId;

    @BeforeEach
    void importTheExampleChecklist() throws Exception {
        send("/api/checklists", Files.readString(Path.of("docs", "ejemplos", "lista.json")));
        checklistId = checklistRepository.findAll().get(0).getId();
    }

    @Test
    void shouldCreateTheExecutionAndCompleteTheHeaderInspection() throws Exception {
        String json = request(checklistId, HEADERS);

        ResultActions result = send("/api/crearEjecucion", json);

        result.andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.checklist.code").value("LST-CAMION"))
                .andExpect(jsonPath("$.inspections[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$.inspections[0].inspector").value("Ana"))
                .andExpect(jsonPath("$.inspections[0].headers[0].value").value("1234ABC"))
                .andExpect(jsonPath("$.inspections[1].status").value("CURRENT"))
                .andExpect(jsonPath("$.inspections[1].items[0].code").value("I1"))
                .andExpect(jsonPath("$.inspections[1].elements[0].name").value("Extintor"));
    }

    @Test
    void shouldReturnTheExecution() throws Exception {
        send("/api/crearEjecucion", request(checklistId, HEADERS));
        Long id = executionRepository.findAll().get(0).getId();

        ResultActions result = mockMvc.perform(get("/api/verEjecucion").header(ApiKeyFilter.HEADER, API_KEY).param("id", id.toString()));

        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.url").value("/executions/" + id));
    }

    @Test
    void shouldAllowSeveralExecutionsInProgressAndReopenAnyOfThem() throws Exception {
        send("/api/crearEjecucion", request(checklistId, HEADERS));
        send("/api/crearEjecucion", request(checklistId, HEADERS));
        Long first = executionRepository.findAll().get(0).getId();

        executionService.reopen(first);

        assertEquals(2, executionRepository.count());
    }

    @Test
    void shouldCreateNothing_whenARequiredHeaderIsMissing() throws Exception {
        String json = request(checklistId, "{}");

        ResultActions result = send("/api/crearEjecucion", json);

        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No se puede completar la inspecci\u00f3n. Falta: Matr\u00edcula"));
        assertEquals(0, executionRepository.count());
    }

    @Test
    void shouldRejectUnknownHeadersAndInvalidValues() throws Exception {
        String unknown = request(checklistId, "{\"MAT\":\"1\",\"XXX\":\"1\"}");
        String number = request(checklistId, "{\"MAT\":\"1\",\"KM\":\"mil\"}");
        String option = request(checklistId, "{\"MAT\":\"1\",\"TUR\":\"Madrugada\"}");

        ResultActions unknownResult = send("/api/crearEjecucion", unknown);
        ResultActions numberResult = send("/api/crearEjecucion", number);
        ResultActions optionResult = send("/api/crearEjecucion", option);

        unknownResult.andExpect(status().isBadRequest());
        numberResult.andExpect(status().isBadRequest());
        optionResult.andExpect(status().isBadRequest());
        assertEquals(0, executionRepository.count());
    }

    @Test
    void shouldAssignTheInspectorToTheFirstPhase_whenThereAreNoHeaders() throws Exception {
        send("/api/checklists", """
                {"code":"SIN","name":"Sin cabeceras","phases":[{"code":"F","name":"Fase"}]}""");
        Long id = checklistRepository.findAll().stream()
                .filter(checklist -> "SIN".equals(checklist.getCode()))
                .findFirst().orElseThrow().getId();

        ResultActions result = send("/api/crearEjecucion", request(id, "{}"));

        result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.inspections[0].code").value("I-01"))
                .andExpect(jsonPath("$.inspections[0].status").value("CURRENT"))
                .andExpect(jsonPath("$.inspections[0].inspector").value("Ana"));
    }

    @Test
    void shouldValidateTheRequestAndTheIds() throws Exception {
        ResultActions empty = send("/api/crearEjecucion", "{}");
        ResultActions noList = send("/api/crearEjecucion", request(999999L, "{}"));
        ResultActions noExecution = mockMvc.perform(get("/api/verEjecucion").header(ApiKeyFilter.HEADER, API_KEY).param("id", "999999"));
        ResultActions noParameter = mockMvc.perform(get("/api/verEjecucion").header(ApiKeyFilter.HEADER, API_KEY));
        ResultActions badParameter = mockMvc.perform(get("/api/verEjecucion").header(ApiKeyFilter.HEADER, API_KEY).param("id", "x"));

        empty.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.checklistId").exists())
                .andExpect(jsonPath("$.errors.inspector").exists());
        noList.andExpect(status().isNotFound());
        noExecution.andExpect(status().isNotFound());
        noParameter.andExpect(status().isBadRequest());
        badParameter.andExpect(status().isBadRequest());
    }

    private static String request(Long checklistId, String headers) {
        return "{\"checklistId\":" + checklistId + ",\"inspector\":\"Ana\",\"headers\":" + headers + "}";
    }

    private ResultActions send(String url, String json) throws Exception {
        return mockMvc.perform(post(url).header(ApiKeyFilter.HEADER, API_KEY).contentType(MediaType.APPLICATION_JSON)
                .characterEncoding(StandardCharsets.UTF_8).content(json));
    }
}
