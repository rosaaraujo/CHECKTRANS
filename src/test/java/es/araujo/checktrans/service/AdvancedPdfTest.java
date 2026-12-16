package es.araujo.checktrans.service;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.ChecklistExecutionItem;
import es.araujo.checktrans.domain.ChecklistExecutionPhase;
import es.araujo.checktrans.domain.ChecklistExecutionPhoto;
import es.araujo.checktrans.domain.ElementResult;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.PdfLayoutDTO;
import es.araujo.checktrans.repository.ChecklistExecutionPhotoRepository;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdvancedPdfTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    private static final Pattern IMAGE = Pattern.compile(
            "([\\d.]+) 0 0 ([\\d.]+) ([\\d.]+) ([\\d.]+) cm /\\w+ Do");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExecutionPdfService pdfService;

    @Autowired
    private PdfLayoutService layoutService;

    @Autowired
    private ChecklistExecutionService executionService;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Autowired
    private ChecklistExecutionRepository executionRepository;

    @Autowired
    private ChecklistExecutionPhotoRepository photoRepository;

    @MockitoBean
    private MapThumbnailService mapService;

    private Long checklistId;

    private ChecklistExecution execution;

    private ChecklistExecutionPhase cabin;

    @BeforeEach
    void finishExecution() throws Exception {
        String json = """
                {"code":"LC-1","name":"Camiones <A&B>",
                 "headers":[{"code":"M","label":"Matrícula","headerType":"TEXT"}],
                 "phases":[{"code":"F","name":"Cabina","items":[
                  {"code":"A","description":"Cinturones","itemType":"YES_NO_NA"},
                  {"code":"B","description":"Golpe","itemType":"PHOTO"},
                  {"code":"C","description":"Lugar","itemType":"GPS"}],
                  "elements":[{"name":"Ejes","characteristics":[{"name":"Estado","type":"TEXT"}]}]},
                 {"code":"G","name":"Remolque","items":[
                  {"code":"A","description":"Puertas","itemType":"YES_NO_NA"}]}]}
                """;
        mockMvc.perform(post("/api/checklists").header(ApiKeyFilter.HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8)
                        .content(json))
                .andExpect(status().isCreated());
        checklistId = checklistRepository.findAll().get(0).getId();
        Long id = executionService.startExecution(checklistId).getId();
        execution = executionRepository.findById(id).orElseThrow();
        execution.getPhases().get(0).getHeaders().get(0).setValue("1234 ÑBC");
        cabin = execution.getPhases().get(1);
        cabin.setInspectorName("Inés Pérez");
        item(0).setValue("SI");
        execution.getPhases().get(2).getItems().get(0).setValue("NO");
        execution.getPhases().get(2).getItems().get(0).setObservations("Bisagra rota");
        for (ChecklistExecutionPhase phase : execution.getPhases()) {
            phase.setInspectionDate(LocalDateTime.of(2026, 12, 16, 10, 0));
            phase.setCompletedAt(LocalDateTime.of(2026, 12, 16, 10, 0));
        }
        execution.setStatus(ExecutionStatus.COMPLETED);
        execution.setEndDateTime(LocalDateTime.of(2026, 12, 16, 10, 0));
        executionRepository.saveAndFlush(execution);
    }

    @Test
    void shouldPrintOnlyThePiecesOfTheDesign() throws Exception {
        design(piece("LIST_NAME", null, null, 10, 10, 190, 10), piece("HEADER", null, "M", 10, 25, 90, 8),
                piece("EXECUTION_STATUS", null, null, 110, 25, 50, 8),
                piece("PHASE_INSPECTOR", "F", null, 10, 40, 90, 8), piece("ITEM", "G", "A", 10, 55, 90, 12));

        PdfReader reader = new PdfReader(pdf());
        String text = text(reader);

        assertEquals(1, reader.getNumberOfPages());
        for (String expected : List.of("Camiones <A&B>", "Matrícula: 1234 ÑBC", "Estado: Completada",
                "Inspector: Inés Pérez", "Puertas: NO", "Observaciones: Bisagra rota")) {
            assertTrue(text.contains(expected), expected + " -> " + text);
        }
        assertFalse(text.contains("Cinturones"));
        assertFalse(text.contains("EN CURSO"));
        assertFalse(text.contains("completo en el PDF b\u00e1sico"));
    }

    @Test
    void shouldPlaceAPhotoInsideItsPieceWithoutDeformingIt() throws Exception {
        item(1).setValue(photoRepository.saveAndFlush(
                new ChecklistExecutionPhoto(item(1).getId(), jpeg())).getId().toString());
        design(piece("ITEM", "F", "B", 100, 150, 60, 45));

        Matcher image = IMAGE.matcher(new String(new PdfReader(pdf()).getPageContent(1), StandardCharsets.ISO_8859_1));

        assertTrue(image.find());
        double width = millimetres(image.group(1));
        double height = millimetres(image.group(2));
        double left = millimetres(image.group(3));
        double top = 297 - millimetres(image.group(4)) - height;
        assertEquals(2, width / height, 0.02);
        assertTrue(left >= 100 && left + width <= 160, left + " " + width);
        assertTrue(top >= 150 && top + height <= 195, top + " " + height);
    }

    @Test
    void shouldPlaceThePhotosOfATableInsideIt() throws Exception {
        item(1).setValue(photoRepository.saveAndFlush(
                new ChecklistExecutionPhoto(item(1).getId(), jpeg())).getId().toString());
        design(piece("PHASE_TABLE", "F", null, 10, 10, 100, 80));

        Matcher image = IMAGE.matcher(new String(new PdfReader(pdf()).getPageContent(1), StandardCharsets.ISO_8859_1));

        assertTrue(image.find());
        assertTrue(millimetres(image.group(1)) <= 24);
        assertTrue(millimetres(image.group(3)) + millimetres(image.group(1)) < 110);
    }

    @Test
    void shouldReduceTheContentUntilItFitsInTheOnlyPage() throws Exception {
        cabin.setObservations("INICIO " + "texto largo ".repeat(60) + "FINAL");
        units(30);
        design(piece("PHASE_OBSERVATIONS", "F", null, 10, 10, 90, 20),
                piece("ELEMENT_TABLE", "F", "Ejes", 10, 40, 190, 100));

        PdfReader reader = new PdfReader(pdf());
        String text = text(reader);

        assertEquals(1, reader.getNumberOfPages());
        assertTrue(text.contains("INICIO"));
        assertTrue(text.contains("FINAL"));
        assertTrue(text.contains("unidad-30"));
        assertFalse(text.contains("completo en el PDF b\u00e1sico"));
    }

    @Test
    void shouldWarnWhenTheContentDoesNotFitEvenWithTheSmallestLetter() throws Exception {
        units(100);
        design(piece("ELEMENT_TABLE", "F", "Ejes", 10, 40, 190, 40));

        PdfReader reader = new PdfReader(pdf());
        String text = text(reader);

        assertEquals(1, reader.getNumberOfPages());
        assertTrue(text.contains("unidad-1"));
        assertFalse(text.contains("unidad-100"));
        assertTrue(text.contains("completo en el PDF b\u00e1sico"));
    }

    @Test
    void shouldApplyTheLookOfEachPiece() throws Exception {
        design(styled(piece("HEADER", null, "M", 10, 10, 90, 12), "{\"size\":16,\"bold\":true,\"color\":\"#ff0000\","
                        + "\"align\":\"RIGHT\",\"border\":2,\"background\":\"#00ff00\",\"label\":false}"),
                styled(piece("PHASE_TABLE", "F", null, 10, 40, 190, 60), "{\"label\":false}"));

        PdfReader reader = new PdfReader(pdf());
        String drawing = new String(reader.getPageContent(1), StandardCharsets.ISO_8859_1);
        String text = text(reader);

        assertTrue(text.contains("1234 \u00d1BC"));
        assertFalse(text.contains("Matr\u00edcula"));
        assertTrue(text.contains("Cinturones"));
        assertFalse(text.contains("Cabina"));
        assertTrue(Pattern.compile("(?m)^1 0 0 rg").matcher(drawing).find(), drawing);
        assertTrue(Pattern.compile("(?m)^0 1 0 rg").matcher(drawing).find(), drawing);
        assertTrue(Pattern.compile(" (16|16.0\\d|15.9\\d) Tf").matcher(drawing).find(), drawing);
    }

    @Test
    void shouldDrawTextsLinesBoxesAndImages() throws Exception {
        Long imageId = layoutService.addImage(checklistId, jpeg()).id();
        design(text("Transportes <Ejemplo> & hijos\nSegunda l\u00ednea"), piece("BOX", null, null, 10, 40, 90, 40),
                styled(piece("LINE", null, null, 10, 90, 190, 5), "{\"color\":\"#0000ff\"}"),
                piece("IMAGE", null, imageId.toString(), 100, 150, 60, 45),
                piece("IMAGE", null, "999999", 10, 200, 60, 45));

        PdfReader reader = new PdfReader(pdf());
        String drawing = new String(reader.getPageContent(1), StandardCharsets.ISO_8859_1);
        Matcher image = IMAGE.matcher(drawing);

        assertEquals(1, reader.getNumberOfPages());
        assertTrue(text(reader).contains("Transportes <Ejemplo> & hijos"));
        assertTrue(text(reader).contains("Segunda l\u00ednea"));
        assertTrue(Pattern.compile("(?m)^0 0 1 rg").matcher(drawing).find(), drawing);
        assertTrue(image.find());
        double width = millimetres(image.group(1));
        assertEquals(2, width / millimetres(image.group(2)), 0.02);
        assertTrue(width > 55 && width <= 60, String.valueOf(width));
        assertFalse(image.find());
    }

    @Test
    void shouldLeaveBlankThePartsThatNoLongerExist() throws Exception {
        design(piece("HEADER", null, "BORRADA", 10, 10, 90, 8), piece("ITEM", "X", "A", 10, 30, 90, 8),
                piece("LIST_CODE", null, null, 10, 280, 60, 15));

        PdfReader reader = new PdfReader(pdf());

        assertEquals(1, reader.getNumberOfPages());
        assertEquals("Código: LC-1", text(reader).trim());
    }

    @Test
    void shouldWarnWhenTheExecutionIsInProgress() throws Exception {
        execution.setStatus(ExecutionStatus.IN_PROGRESS);
        execution.getPhases().get(1).setCompletedAt(null);
        execution.getPhases().get(2).setCompletedAt(null);
        executionRepository.saveAndFlush(execution);
        design(piece("PHASE_TABLE", "F", null, 10, 10, 190, 60), piece("PHASE_TABLE", "G", null, 10, 80, 190, 60));

        String text = text(new PdfReader(pdf()));

        assertTrue(text.contains("EN CURSO: este documento no es definitivo"));
        assertTrue(text.contains("Cinturones"));
        assertTrue(text.contains("Remolque: Pendiente de rellenar"));
    }

    @Test
    void shouldAskOnlyForTheMapsOfTheDesign() throws Exception {
        item(2).setValue("40.416775,-3.703790,12");
        design(piece("LIST_NAME", null, null, 10, 10, 190, 10));
        pdf();
        verify(mapService).thumbnails(Map.of());

        layoutService.save(checklistId, new PdfLayoutDTO(1, "[" + piece("ITEM", "F", "C", 10, 10, 60, 45) + "]"));

        assertTrue(text(new PdfReader(pdf())).contains("40.416775, -3.703790"));
        verify(mapService).thumbnails(Map.of(item(2).getId(), "40.416775,-3.703790,12"));
    }

    @Test
    void shouldOfferItOnlyWhenTheListHasADesign() throws Exception {
        String url = "/executions/" + execution.getId() + "/pdf/advanced";
        for (String page : List.of("/executions", "/executions/" + execution.getId())) {
            mockMvc.perform(get(page).with(user("cons").roles("VIEWER")))
                    .andExpect(content().string(not(containsString(url))));
        }
        mockMvc.perform(get(url).with(user("cons").roles("VIEWER"))).andExpect(status().isNotFound());

        design(piece("LIST_NAME", null, null, 10, 10, 190, 10));

        for (String page : List.of("/executions", "/executions/" + execution.getId())) {
            mockMvc.perform(get(page).with(user("cons").roles("VIEWER")))
                    .andExpect(content().string(containsString(url)));
        }
        mockMvc.perform(get(url).with(user("cons").roles("VIEWER")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }

    @Test
    void shouldPreviewTheDesignWithoutSavingIt() throws Exception {
        String design = "[" + piece("HEADER", null, "M", 10, 10, 90, 8) + "]";

        MockHttpServletResponse response = preview("ADMIN", design);

        assertEquals(200, response.getStatus());
        assertTrue(response.getHeader("Content-Disposition").startsWith("inline"));
        assertTrue(text(new PdfReader(response.getContentAsByteArray())).contains("1234 ÑBC"));
        assertEquals(0, layoutService.find(checklistId).revision());
        assertEquals(400, preview("ADMIN", "[]").getStatus());
        assertEquals(400, preview("ADMIN", "nada").getStatus());
        assertEquals(403, preview("INSPECTOR", design).getStatus());
    }

    @Test
    void shouldPreviewAListThatWasNeverInspected() throws Exception {
        executionRepository.delete(execution);
        executionRepository.flush();

        MockHttpServletResponse response = preview("ADMIN", "[" + piece("PHASE_TABLE", "F", null, 10, 10, 190, 80)
                + "," + piece("EXECUTION_NUMBER", null, null, 10, 100, 40, 8) + "]");

        String text = text(new PdfReader(response.getContentAsByteArray()));
        assertTrue(text.contains("Cinturones"));
        assertTrue(text.contains("Sin respuesta"));
        assertEquals(0, executionRepository.count());
    }

    private void units(int quantity) {
        cabin.setElements(List.of(new ElementResult("Ejes", cabin.getElements().get(0).characteristics(), quantity,
                IntStream.rangeClosed(1, quantity).mapToObj(i -> List.of("unidad-" + i)).toList())));
        executionRepository.saveAndFlush(execution);
    }

    private MockHttpServletResponse preview(String role, String design) throws Exception {
        return mockMvc.perform(post("/checklists/" + checklistId + "/pdf-layout/preview")
                        .param("content", design).with(user("u").roles(role)).with(csrf()))
                .andReturn().getResponse();
    }

    private ChecklistExecutionItem item(int index) {
        return cabin.getItems().get(index);
    }

    private void design(String... pieces) {
        layoutService.save(checklistId, new PdfLayoutDTO(0, "[" + String.join(",", pieces) + "]"));
    }

    private byte[] pdf() {
        return pdfService.advanced(execution.getId()).content();
    }

    private static String piece(String type, String phase, String code, int x, int y, int width, int height) {
        return "{\"type\":\"%s\",\"phase\":%s,\"code\":%s,\"page\":1,\"x\":%d,\"y\":%d,\"width\":%d,\"height\":%d}"
                .formatted(type, quoted(phase), quoted(code), x, y, width, height);
    }

    private static String styled(String piece, String style) {
        return piece.substring(0, piece.length() - 1) + ",\"style\":" + style + "}";
    }

    private static String text(String value) throws Exception {
        String piece = piece("TEXT", null, null, 10, 10, 90, 20);
        return piece.substring(0, piece.length() - 1) + ",\"text\":"
                + new ObjectMapper().writeValueAsString(value) + "}";
    }

    private static String quoted(String value) {
        return value == null ? null : "\"" + value + "\"";
    }

    private static double millimetres(String points) {
        return Double.parseDouble(points) * 25.4 / 72;
    }

    private static String text(PdfReader reader) throws Exception {
        StringBuilder text = new StringBuilder();
        PdfTextExtractor extractor = new PdfTextExtractor(reader);
        for (int page = 1; page <= reader.getNumberOfPages(); page++) {
            text.append(extractor.getTextFromPage(page)).append('\n');
        }
        return text.toString();
    }

    private static byte[] jpeg() throws Exception {
        BufferedImage image = new BufferedImage(800, 400, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.ORANGE);
        graphics.fillRect(0, 0, 800, 400);
        graphics.dispose();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", output);
        return output.toByteArray();
    }
}
