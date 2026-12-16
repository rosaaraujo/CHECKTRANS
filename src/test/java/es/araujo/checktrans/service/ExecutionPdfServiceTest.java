package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.ChecklistExecutionItem;
import es.araujo.checktrans.domain.ChecklistExecutionPhase;
import es.araujo.checktrans.domain.ChecklistExecutionPhoto;
import es.araujo.checktrans.domain.ElementResult;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.repository.ChecklistExecutionPhotoRepository;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ExecutionPdfServiceTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExecutionPdfService pdfService;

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

    private ChecklistExecution execution;

    private ChecklistExecutionPhase cabin;

    @BeforeEach
    void startExecution() throws Exception {
        String json = """
                {"code":"LC/\u00d17","name":"Revisi\u00f3n de cami\u00f3n <A&B>",
                 "headers":[{"code":"M","label":"Matr\u00edcula","headerType":"TEXT"},
                            {"code":"S","label":"Salida","headerType":"DATE"}],
                 "phases":[{"code":"F","name":"Cabina","items":[
                  {"code":"A","description":"Cinturones","itemType":"YES_NO_NA"},
                  {"code":"B","description":"Luces","itemType":"YES_NO_NA"},
                  {"code":"C","description":"Pr\u00f3xima ITV","itemType":"DATE"},
                  {"code":"D","description":"Lugar","itemType":"GPS"},
                  {"code":"E","description":"Golpe lateral","itemType":"PHOTO"}],
                  "elements":[{"name":"Ejes","characteristics":[{"name":"Estado","type":"TEXT"}]}]},
                 {"code":"G","name":"Remolque","items":[
                  {"code":"A","description":"Puertas traseras","itemType":"YES_NO_NA"}]}]}
                """;
        mockMvc.perform(post("/api/checklists").header(ApiKeyFilter.HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8)
                        .content(json))
                .andExpect(status().isCreated());
        Long id = executionService.startExecution(checklistRepository.findAll().get(0).getId()).getId();
        execution = executionRepository.findById(id).orElseThrow();
        execution.setStartDateTime(LocalDateTime.of(2026, 12, 16, 9, 5));
        execution.getPhases().get(0).getHeaders().get(0).setValue("1234 \u00d1BC");
        execution.getPhases().get(0).getHeaders().get(1).setValue("2026-12-17");
        execution.getPhases().get(0).setInspectorName("In\u00e9s P\u00e9rez");
        execution.getPhases().get(0).setInspectionDate(LocalDateTime.of(2026, 12, 16, 9, 10));
        execution.getPhases().get(0).setCompletedAt(LocalDateTime.of(2026, 12, 16, 9, 10));
        cabin = execution.getPhases().get(1);
        item(0).setValue("SI");
        executionRepository.saveAndFlush(execution);
    }

    @Test
    void shouldWarnThatAnExecutionInProgressIsNotFinal() throws Exception {
        String text = text(pdf());

        assertTrue(text.contains("EN CURSO: este documento no es definitivo"));
        assertTrue(text.contains("Sin completar"));
        assertTrue(text.contains("Sin respuesta"));
        assertTrue(text.contains("Pendiente de rellenar"));
        assertFalse(text.contains("Puertas traseras"));
    }

    @Test
    void shouldIncludeEverythingWrittenInAFinishedExecution() throws Exception {
        item(1).setValue("NO");
        item(1).setObservations("Piloto <fundido> & \"roto\" \u20ac");
        item(2).setValue("2027-01-31");
        item(3).setValue("40.416775,-3.703790,12");
        cabin.setElements(List.of(new ElementResult(cabin.getElements().get(0).name(),
                cabin.getElements().get(0).characteristics(), 2, List.of(List.of("Bien"), List.of("Gastado")))));
        cabin.setObservations("Primera l\u00ednea\nSegunda l\u00ednea");
        finish();

        String text = text(pdf());

        for (String expected : List.of("Revisi\u00f3n de cami\u00f3n <A&B>", "Cabina",
                "1234 \u00d1BC", "17/12/2026", "In\u00e9s P\u00e9rez",
                "Piloto <fundido> & \"roto\" \u20ac", "31/01/2027", "40.416775, -3.703790", "Precisi\u00f3n: 12 m",
                "Ejes: 2", "Gastado", "Primera l\u00ednea", "Segunda l\u00ednea", "Puertas traseras",
                "P\u00e1gina 1 de 1")) {
            assertTrue(text.contains(expected), expected + " -> " + text);
        }
        for (String removed : List.of("EN CURSO", "Datos de cabecera", "Estado Completada", "Avance", "Resumen",
                "16/12/2026 09:05", "SI: 1")) {
            assertFalse(text.contains(removed), removed + " -> " + text);
        }
        assertFalse(text.contains("Anexo"));
    }

    @Test
    void shouldStartWithTheListNameWhenThereAreNoHeaders() throws Exception {
        execution.getPhases().remove(0);
        executionRepository.saveAndFlush(execution);

        String text = text(pdf());

        assertTrue(text.contains("Revisi\u00f3n de cami\u00f3n <A&B>"));
        assertTrue(text.contains("Cabina"));
        assertFalse(text.contains("Matr\u00edcula"));
    }

    @Test
    void shouldAddThePhotosInAnAnnex() throws Exception {
        executionService.attachPhoto(execution.getId(), cabin.getId(), item(4).getId(), jpeg());

        PdfReader reader = new PdfReader(pdf());

        assertEquals(2, reader.getNumberOfPages());
        String annex = new PdfTextExtractor(reader).getTextFromPage(2);
        assertTrue(annex.contains("Anexo: fotos"));
        assertTrue(annex.contains("Golpe lateral"));
        assertEquals(1, images(reader));
    }

    @Test
    void shouldShowTheMapOfALocation() throws Exception {
        item(3).setValue("40.416775,-3.703790,12");
        when(mapService.thumbnails(Map.of(item(3).getId(), "40.416775,-3.703790,12")))
                .thenReturn(Map.of(item(3).getId(), jpeg()));

        PdfReader reader = new PdfReader(pdf());
        String text = text(reader);

        assertEquals(1, images(reader));
        assertTrue(text.contains("\u00a9 OpenStreetMap contributors"));
        assertTrue(text.contains("40.416775, -3.703790"));
    }

    @Test
    void shouldKeepTheCoordinatesWhenThereIsNoMap() throws Exception {
        item(3).setValue("40.416775,-3.703790,12");

        PdfReader reader = new PdfReader(pdf());
        String text = text(reader);

        assertEquals(0, images(reader));
        assertFalse(text.contains("OpenStreetMap"));
        assertTrue(text.contains("40.416775, -3.703790"));
        assertTrue(text.contains("Ver en el mapa"));
    }

    @Test
    void shouldStillBeCreatedWhenAPhotoIsMissingOrDamaged() throws Exception {
        Long photoId = photoRepository.saveAndFlush(new ChecklistExecutionPhoto(item(4).getId(),
                new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0, 1, 2})).getId();
        item(4).setValue(photoId.toString());
        assertTrue(text(pdf()).contains("Foto no disponible"));

        item(4).setValue(String.valueOf(photoId + 1000));

        assertTrue(text(pdf()).contains("Foto no disponible"));
    }

    @Test
    void shouldPaginateLongContentWithoutLosingIt() throws Exception {
        item(0).setObservations("INICIO " + "texto largo ".repeat(900) + " FINAL");
        item(1).setObservations("X".repeat(400) + "Z9");
        cabin.setElements(List.of(new ElementResult("Ejes", cabin.getElements().get(0).characteristics(), 100,
                IntStream.rangeClosed(1, 100).mapToObj(i -> List.of("unidad-" + i)).toList())));
        executionRepository.saveAndFlush(execution);

        PdfReader reader = new PdfReader(pdf());
        String text = text(reader);

        assertTrue(reader.getNumberOfPages() > 3);
        assertTrue(text.contains("INICIO"));
        assertTrue(text.contains("FINAL"));
        assertTrue(text.contains("Z9"));
        assertTrue(text.contains("unidad-100"));
    }

    @Test
    void shouldIgnoreCharactersThatCannotBePrinted() throws Exception {
        item(0).setObservations("antes \u0001 \ud83d\ude9a despu\u00e9s");
        executionRepository.saveAndFlush(execution);

        assertTrue(text(pdf()).contains("despu\u00e9s"));
    }

    @Test
    void shouldDownloadItWithAnyRole() throws Exception {
        String name = "LC__7_" + execution.getId() + "_2026-12-16.pdf";
        for (String role : List.of("ADMIN", "INSPECTOR", "VIEWER")) {
            mockMvc.perform(get("/executions/" + execution.getId() + "/pdf")
                            .with(user(role.toLowerCase(Locale.ROOT)).roles(role)))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                    .andExpect(header().string("Content-Disposition", "attachment; filename=\"" + name + "\""));
        }
    }

    @Test
    void shouldAskForLoginAndRejectAnUnknownExecution() throws Exception {
        mockMvc.perform(get("/executions/" + execution.getId() + "/pdf"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/executions/999999/pdf").with(user("cons").roles("VIEWER")))
                .andExpect(status().isNotFound());
    }

    private ChecklistExecutionItem item(int index) {
        return cabin.getItems().get(index);
    }

    private void finish() {
        for (ChecklistExecutionPhase phase : execution.getPhases()) {
            phase.setInspectionDate(LocalDateTime.of(2026, 12, 16, 10, 0));
            phase.setCompletedAt(LocalDateTime.of(2026, 12, 16, 10, 0));
        }
        execution.setStatus(ExecutionStatus.COMPLETED);
        execution.setEndDateTime(LocalDateTime.of(2026, 12, 16, 10, 0));
        executionRepository.saveAndFlush(execution);
    }

    private byte[] pdf() {
        return pdfService.basic(execution.getId()).content();
    }

    private static String text(byte[] pdf) throws Exception {
        return text(new PdfReader(pdf));
    }

    private static String text(PdfReader reader) throws Exception {
        StringBuilder text = new StringBuilder();
        PdfTextExtractor extractor = new PdfTextExtractor(reader);
        for (int page = 1; page <= reader.getNumberOfPages(); page++) {
            text.append(extractor.getTextFromPage(page)).append('\n');
        }
        return text.toString();
    }

    private static int images(PdfReader reader) {
        int images = 0;
        for (int i = 1; i < reader.getXrefSize(); i++) {
            if (String.valueOf(reader.getPdfObject(i)).contains("XObject") && reader.getPdfObject(i).isStream()) {
                images++;
            }
        }
        return images;
    }

    private static byte[] jpeg() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1600, 1200, BufferedImage.TYPE_INT_RGB), "jpg", output);
        return output.toByteArray();
    }
}
