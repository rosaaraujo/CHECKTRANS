package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.PdfLayoutDTO;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.service.ExecutionExcelService;
import es.araujo.checktrans.service.PdfLayoutService;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ExecutionSearchApiTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    private static final LocalDate DAY = LocalDate.of(2026, 3, 10);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ChecklistExecutionRepository executionRepository;

    @Autowired
    private PdfLayoutService layoutService;

    private Long truck;

    private Long van;

    private Long first;

    private Long second;

    private Long third;

    @BeforeEach
    void createExecutions() throws Exception {
        truck = send("/api/checklists", """
                {"code":"CAM","name":"Camión","headers":[
                 {"code":"MAT","label":"Matrícula","headerType":"TEXT","required":true},
                 {"code":"KM","label":"Kilómetros","headerType":"NUMBER"}],
                 "phases":[{"code":"F","name":"Cabina","items":[
                 {"code":"A","description":"Luces","itemType":"YES_NO_NA"}]}]}
                """);
        van = send("/api/checklists", """
                {"code":"FUR","name":"Furgoneta","phases":[{"code":"F","name":"Cabina","items":[
                 {"code":"A","description":"Luces","itemType":"YES_NO_NA"}]}]}
                """);
        first = start(truck, "Inés", "{\"MAT\":\"1234 ABC\"}", DAY.atTime(8, 0), ExecutionStatus.IN_PROGRESS);
        second = start(truck, "Luis", "{\"MAT\":\"9999 ZZZ\",\"KM\":\"1500\"}", DAY.atTime(23, 59),
                ExecutionStatus.APPROVED);
        third = start(van, "Luis", "{}", DAY.plusDays(1).atStartOfDay(), ExecutionStatus.IN_PROGRESS);
    }

    @Test
    void shouldSummarizeTheExecutionsFromNewestToOldest() throws Exception {
        search("")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id", contains(id(third), id(second), id(first))))
                .andExpect(jsonPath("$.items[0].headers").isEmpty())
                .andExpect(jsonPath("$.items[1].status").value("APPROVED"))
                .andExpect(jsonPath("$.items[1].headers.KM").value("1500"))
                .andExpect(jsonPath("$.items[2].headers.MAT").value("1234 ABC"))
                .andExpect(jsonPath("$.items[2].headers.KM").value(nullValue()))
                .andExpect(jsonPath("$.items[2].inspectors", contains("Inés")))
                .andExpect(jsonPath("$.items[2].completedInspections").value(1))
                .andExpect(jsonPath("$.items[2].totalInspections").value(2))
                .andExpect(jsonPath("$.items[2].checklist.code").value("CAM"))
                .andExpect(jsonPath("$.items[2].checklist.version").value(1))
                .andExpect(jsonPath("$.items[2].advancedPdf").value(false))
                .andExpect(jsonPath("$.items[2].url").value("/executions/" + first));
        search("size=2&page=1").andExpect(jsonPath("$.items[*].id", contains(id(first))))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void shouldApplyEachFilterAndCombineThem() throws Exception {
        search("text=1234 abc").andExpect(jsonPath("$.items[*].id", contains(id(first))));
        search("inspector=ines").andExpect(jsonPath("$.items[*].id", contains(id(first))));
        search("status=APPROVED").andExpect(jsonPath("$.items[*].id", contains(id(second))));
        search("checklistId=" + van).andExpect(jsonPath("$.items[*].id", contains(id(third))));
        search("from=2026-03-10&to=2026-03-10")
                .andExpect(jsonPath("$.items[*].id", containsInAnyOrder(id(first), id(second))));
        search("from=2026-03-11").andExpect(jsonPath("$.items[*].id", contains(id(third))));
        search("inspector=luis&checklistId=" + truck).andExpect(jsonPath("$.items[*].id", contains(id(second))));
        search("inspector=luis&status=REJECTED").andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void shouldDownloadTheSameReportsAsTheScreens() throws Exception {
        layoutService.save(truck, new PdfLayoutDTO(0, "[{\"type\":\"LIST_NAME\",\"phase\":null,\"code\":null,"
                + "\"page\":1,\"x\":10,\"y\":10,\"width\":190,\"height\":10}]"));

        sameFile("/api/descargarPdf?id=" + first, "/executions/" + first + "/pdf");
        sameFile("/api/descargarPdf?tipo=avanzado&id=" + first, "/executions/" + first + "/pdf/advanced");
        sameFile("/api/descargarExcel?ids=" + first + "," + third,
                "/executions/excel?ids=" + first + "," + third);
        search("checklistId=" + truck).andExpect(jsonPath("$.items[0].advancedPdf").value(true));
    }

    @Test
    void shouldPutTheRequestedExecutionsInTheExcel() throws Exception {
        byte[] excel = read("/api/descargarExcel?ids=" + third + "," + first + "," + first)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();

        try (ReadableWorkbook workbook = new ReadableWorkbook(new ByteArrayInputStream(excel))) {
            assertEquals(3, workbook.getFirstSheet().read().size());
        }
    }

    @Test
    void shouldRejectAnIncompleteExcelNamingWhatIsMissing() throws Exception {
        read("/api/descargarExcel?ids=999999," + first + ",888888")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existen estas ejecuciones: 888888, 999999"));
        String tooMany = IntStream.rangeClosed(1, ExecutionExcelService.MAX_EXECUTIONS + 1)
                .mapToObj(String::valueOf).collect(Collectors.joining(","));
        for (String ids : new String[] {"", ",", "a", tooMany}) {
            read("/api/descargarExcel?ids=" + ids).andExpect(status().isBadRequest());
        }
        read("/api/descargarExcel").andExpect(status().isBadRequest());
    }

    @Test
    void shouldExplainInvalidRequestsInJson() throws Exception {
        search("from=2026-03-11&to=2026-03-10").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El valor de 'from' no es válido: es posterior a 'to'"));
        search("status=OTRO").andExpect(status().isBadRequest());
        search("from=ayer").andExpect(status().isBadRequest());
        search("size=101").andExpect(status().isBadRequest());
        read("/api/descargarPdf?tipo=otro&id=" + first).andExpect(status().isBadRequest());
        read("/api/descargarPdf?id=999999").andExpect(status().isNotFound());
        mockMvc.perform(get("/api/descargarPdf?tipo=avanzado&id=" + first).header(ApiKeyFilter.HEADER, API_KEY)
                        .accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("La lista no tiene diseño de PDF avanzado"));
        for (String url : new String[] {"/api/buscarEjecuciones", "/api/descargarPdf?id=" + first,
                "/api/descargarExcel?ids=" + first}) {
            mockMvc.perform(get(url)).andExpect(status().isUnauthorized());
        }
    }

    private void sameFile(String api, String screen) throws Exception {
        var expected = mockMvc.perform(get(screen).with(user("a").roles("ADMIN"))).andReturn().getResponse();
        read(api).andExpect(status().isOk())
                .andExpect(content().contentType(expected.getContentType()))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        expected.getHeader(HttpHeaders.CONTENT_DISPOSITION)))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")))
                .andExpect(result -> assertTrue(result.getResponse().getContentAsByteArray().length > 1000));
    }

    private Long start(Long checklistId, String inspector, String headers, LocalDateTime date,
                       ExecutionStatus status) throws Exception {
        Long id = send("/api/crearEjecucion", "{\"checklistId\":%d,\"inspector\":\"%s\",\"headers\":%s}"
                .formatted(checklistId, inspector, headers));
        ChecklistExecution execution = executionRepository.findById(id).orElseThrow();
        execution.setStartDateTime(date);
        execution.setStatus(status);
        executionRepository.saveAndFlush(execution);
        return id;
    }

    private static int id(Long id) {
        return id.intValue();
    }

    private ResultActions search(String query) throws Exception {
        return read("/api/buscarEjecuciones?" + query);
    }

    private ResultActions read(String url) throws Exception {
        return mockMvc.perform(get(URI.create(url.replace(" ", "%20"))).header(ApiKeyFilter.HEADER, API_KEY));
    }

    private Long send(String url, String json) throws Exception {
        String body = mockMvc.perform(post(url).header(ApiKeyFilter.HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(body).get("id").asLong();
    }
}
