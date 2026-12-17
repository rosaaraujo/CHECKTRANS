package es.araujo.checktrans.service;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.ChecklistExecutionItem;
import es.araujo.checktrans.domain.ChecklistExecutionPhase;
import es.araujo.checktrans.domain.ElementResult;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.exception.ExcelExportException;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import org.dhatim.fastexcel.reader.CellType;
import org.dhatim.fastexcel.reader.ReadableWorkbook;
import org.dhatim.fastexcel.reader.Row;
import org.dhatim.fastexcel.reader.Sheet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ExecutionExcelServiceTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExecutionExcelService excelService;

    @Autowired
    private ChecklistExecutionService executionService;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Autowired
    private ChecklistExecutionRepository executionRepository;

    private ChecklistExecution truck;

    private ChecklistExecution van;

    @BeforeEach
    void createExecutions() throws Exception {
        truck = start("""
                {"code":"CAM/1","name":"Revisión de camión",
                 "headers":[{"code":"M","label":"Matrícula","headerType":"TEXT"},
                            {"code":"K","label":"Kilómetros","headerType":"NUMBER"},
                            {"code":"S","label":"Salida","headerType":"DATE"}],
                 "phases":[{"code":"F","name":"Cabina","items":[
                  {"code":"A","description":"Cinturones","itemType":"YES_NO_NA"},
                  {"code":"B","description":"Luces","itemType":"YES_NO_NA"},
                  {"code":"C","description":"Presión","itemType":"NUMBER"},
                  {"code":"D","description":"Lugar","itemType":"GPS"},
                  {"code":"E","description":"Golpe","itemType":"PHOTO"},
                  {"code":"G","description":"Notas","itemType":"TEXT"}],
                  "elements":[{"name":"Ejes","characteristics":[{"name":"Presión","type":"NUMBER"}]}]}]}
                """);
        van = start("""
                {"code":"FUR-1","name":"Furgoneta",
                 "headers":[{"code":"X","label":"matrícula ","headerType":"TEXT"},
                            {"code":"C","label":"Conductor","headerType":"TEXT"}],
                 "phases":[{"code":"F","name":"Interior","items":[
                  {"code":"A","description":"Asientos","itemType":"YES_NO_NA"}]}]}
                """);
        fill(truck, 0, "1234 ÑBC", "125300,5", "2026-12-17");
        fill(van, 0, "9876 XYZ", "Inés");
        item(truck, 0).setValue("SI");
        item(truck, 1).setValue("NO");
        item(truck, 1).setObservations("=1+1\u0001 \"rota\" <&>");
        item(truck, 2).setValue("8.5");
        item(truck, 3).setValue("40.416775,-3.703790,12");
        item(truck, 4).setValue("7");
        ChecklistExecutionPhase cabin = truck.getPhases().get(1);
        cabin.setInspectorName("Inés Pérez");
        cabin.setInspectionDate(LocalDateTime.of(2026, 12, 16, 9, 10, 33));
        cabin.setElements(List.of(new ElementResult("Ejes", cabin.getElements().get(0).characteristics(), 2,
                List.of(List.of("7.5"), List.of("8")))));
        truck.setStatus(ExecutionStatus.COMPLETED);
        executionRepository.saveAllAndFlush(List.of(truck, van));
    }

    @Test
    void shouldPutEveryExecutionInOneRowAndShareTheHeadersWithTheSameLabel() throws IOException {
        Map<String, List<Row>> sheets = read(excelService.export(List.of(van.getId(), truck.getId())).content());

        assertEquals(List.of("Ejecuciones", "Fases", "Items", "Elementos"), List.copyOf(sheets.keySet()));
        List<Row> rows = sheets.get("Ejecuciones");
        assertEquals(List.of("Ejecución", "Código de lista", "Lista", "Versión", "Estado", "Inicio", "Fin",
                "Matrícula", "Kilómetros", "Salida", "Conductor", "SI", "NO", "NA", "Sin respuesta"), texts(rows.get(0)));
        assertEquals(3, rows.size());
        Row first = rows.get(1);
        assertEquals(BigDecimal.valueOf(truck.getId()), first.getCellAsNumber(0).orElseThrow());
        assertEquals("CAM/1", first.getCellText(1));
        assertEquals("Completada", first.getCellText(4));
        assertEquals(CellType.NUMBER, first.getCell(5).getType());
        assertEquals("1234 ÑBC", first.getCellText(7));
        assertEquals(0, new BigDecimal("125300.5").compareTo(first.getCellAsNumber(8).orElseThrow()));
        assertEquals(LocalDate.of(2026, 12, 17), first.getCellAsDate(9).orElseThrow().toLocalDate());
        assertEquals(List.of("1", "1", "0", "1"), List.of(first.getCellText(11), first.getCellText(12),
                first.getCellText(13), first.getCellText(14)));
        assertEquals("9876 XYZ", rows.get(2).getCellText(7));
        assertEquals("Inés", rows.get(2).getCellText(10));
        assertEquals("En curso", rows.get(2).getCellText(4));
    }

    @Test
    void shouldWriteEachAnswerWithItsTypeAndNeverAsAFormula() throws IOException {
        List<Row> rows = read(excelService.export(List.of(truck.getId(), van.getId())).content()).get("Items");

        assertEquals(8, rows.size());
        assertEquals(List.of("SI", "NO"), List.of(rows.get(1).getCellText(6), rows.get(2).getCellText(6)));
        assertEquals(CellType.STRING, rows.get(2).getCell(7).getType());
        assertEquals("=1+1 \"rota\" <&>", rows.get(2).getCellText(7));
        assertEquals(0, new BigDecimal("8.5").compareTo(rows.get(3).getCellAsNumber(6).orElseThrow()));
        assertEquals("40.416775, -3.703790", rows.get(4).getCellText(6));
        assertEquals("Foto adjunta", rows.get(5).getCellText(6));
        assertEquals("Sin respuesta", rows.get(6).getCellText(6));
        assertEquals("Inés Pérez", rows.get(6).getCellText(8));
        assertEquals(LocalDateTime.of(2026, 12, 16, 9, 10), rows.get(6).getCellAsDate(9).orElseThrow());
        assertEquals("FUR-1", rows.get(7).getCellText(1));
    }

    @Test
    void shouldWritePhasesAndTheElementsOnlyWhenThereAreAny() throws IOException {
        Map<String, List<Row>> both = read(excelService.export(List.of(truck.getId(), van.getId())).content());
        Map<String, List<Row>> withoutElements = read(excelService.export(List.of(van.getId())).content());

        assertEquals(1 + truck.getPhases().size() + van.getPhases().size(), both.get("Fases").size());
        List<Row> elements = both.get("Elementos");
        assertEquals(3, elements.size());
        assertEquals(List.of("Ejes", "2", "Presión", "8"), List.of(elements.get(2).getCellText(3),
                elements.get(2).getCellText(4), elements.get(2).getCellText(5), elements.get(2).getCellText(6)));
        assertEquals(List.of("Ejecuciones", "Fases", "Items"), List.copyOf(withoutElements.keySet()));
    }

    @Test
    void shouldRejectNoneMissingOrTooManyExecutions() {
        List<Long> tooMany = LongStream.rangeClosed(1, ExecutionExcelService.MAX_EXECUTIONS + 1).boxed().toList();

        assertThrows(ExcelExportException.class, () -> excelService.export(List.of()));
        assertThrows(ExcelExportException.class, () -> excelService.export(List.of(999999L)));
        assertTrue(assertThrows(ExcelExportException.class, () -> excelService.export(tooMany))
                .getMessage().contains("201"));
    }

    @Test
    void shouldDownloadWithAnyRoleAndSkipTheOnesThatNoLongerExist() throws Exception {
        mockMvc.perform(get("/executions/excel").param("ids", truck.getId() + "," + van.getId())
                        .with(user("c").roles("VIEWER")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        containsString("ejecuciones_" + LocalDate.now() + ".xlsx")));
        mockMvc.perform(get("/executions/excel").param("ids", truck.getId() + ",999999")
                        .with(user("i").roles("INSPECTOR")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("CAM_1_" + truck.getId() + "_")));
        mockMvc.perform(get("/executions/excel").with(user("c").roles("VIEWER")))
                .andExpect(redirectedUrl("/executions"))
                .andExpect(flash().attributeExists("error"));
        mockMvc.perform(get("/executions/excel").param("ids", "1"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void shouldReturnTheIdsOfTheFilteredExecutions() throws Exception {
        mockMvc.perform(get("/executions/ids").param("text", "9876").with(user("c").roles("VIEWER")))
                .andExpect(status().isOk())
                .andExpect(content().json("[" + van.getId() + "]", org.springframework.test.json.JsonCompareMode.STRICT));
        mockMvc.perform(get("/executions").with(user("c").roles("VIEWER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-select")))
                .andExpect(content().string(containsString("data-max=\"200\"")));
    }

    private ChecklistExecution start(String json) throws Exception {
        mockMvc.perform(post("/api/checklists").header(ApiKeyFilter.HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8)
                        .content(json))
                .andExpect(status().isCreated());
        long checklist = checklistRepository.findAll().stream().mapToLong(c -> c.getId()).max().orElseThrow();
        return executionRepository.findById(executionService.startExecution(checklist).getId()).orElseThrow();
    }

    private static void fill(ChecklistExecution execution, int phase, String... values) {
        for (int i = 0; i < values.length; i++) {
            execution.getPhases().get(phase).getHeaders().get(i).setValue(values[i]);
        }
    }

    private static ChecklistExecutionItem item(ChecklistExecution execution, int index) {
        return execution.getPhases().get(1).getItems().get(index);
    }

    private static List<String> texts(Row row) {
        return IntStream.range(0, row.getCellCount()).mapToObj(row::getCellText).toList();
    }

    private static Map<String, List<Row>> read(byte[] content) throws IOException {
        try (ReadableWorkbook workbook = new ReadableWorkbook(new ByteArrayInputStream(content))) {
            return workbook.getSheets().collect(Collectors.toMap(Sheet::getName, sheet -> {
                try {
                    return sheet.read();
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }, (a, b) -> a, java.util.LinkedHashMap::new));
        }
    }
}
