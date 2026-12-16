package es.araujo.checktrans.service;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.domain.enums.PdfPieceType;
import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.dto.PdfLayoutDTO;
import es.araujo.checktrans.dto.PdfPartDTO;
import es.araujo.checktrans.dto.PdfPartGroupDTO;
import es.araujo.checktrans.exception.PdfLayoutException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.repository.PdfLayoutRepository;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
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
class PdfLayoutServiceTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    private static final String NAME_PIECE = piece("LIST_NAME", null, null, 10, 10, 190, 10);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PdfLayoutService layoutService;

    @Autowired
    private ChecklistService checklistService;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Autowired
    private PdfLayoutRepository layoutRepository;

    private Long checklistId;

    @BeforeEach
    void createChecklist() throws Exception {
        String json = """
                {"code":"LC-1","name":"Camiones",
                 "headers":[{"code":"M","label":"Matricula","headerType":"TEXT"}],
                 "phases":[{"code":"F","name":"Cabina","items":[
                  {"code":"A","description":"Cinturones \\"nuevos\\" <b>","itemType":"YES_NO_NA"},
                  {"code":"B","description":"Golpe","itemType":"PHOTO"}],
                  "elements":[{"name":"Ejes","characteristics":[{"name":"Estado","type":"TEXT"}]}]}]}
                """;
        mockMvc.perform(post("/api/checklists").header(ApiKeyFilter.HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8)
                        .content(json))
                .andExpect(status().isCreated());
        checklistId = checklistRepository.findAll().get(0).getId();
    }

    @Test
    void shouldOfferEveryPartOfTheList() {
        List<PdfPartGroupDTO> groups = layoutService.findParts(checklistId);

        assertEquals(List.of("Lista y ejecución", "Cabeceras", "Cabina"),
                groups.stream().map(PdfPartGroupDTO::name).toList());
        assertEquals("M", groups.get(1).parts().get(0).code());
        List<PdfPartDTO> phase = groups.get(2).parts();
        assertEquals(List.of(PdfPieceType.PHASE_TABLE, PdfPieceType.ELEMENT_TABLE, PdfPieceType.ITEM,
                PdfPieceType.ITEM, PdfPieceType.PHASE_INSPECTOR, PdfPieceType.PHASE_DATE,
                PdfPieceType.PHASE_OBSERVATIONS), phase.stream().map(PdfPartDTO::type).toList());
        assertEquals(2, phase.get(0).rows().size());
        assertEquals(List.of(1), phase.get(0).imageRows());
        assertTrue(phase.stream().allMatch(part -> "F".equals(part.phase())));
    }

    @Test
    void shouldSaveReplaceAndRemoveTheLayout() {
        assertEquals(new PdfLayoutDTO(0, "[]"), layoutService.find(checklistId));

        layoutService.save(checklistId, design(0, NAME_PIECE));
        layoutService.save(checklistId, design(1, NAME_PIECE, piece("ITEM", "F", "A", 10, 30, 90, 8)));

        PdfLayoutDTO saved = layoutService.find(checklistId);
        assertEquals(2, saved.revision());
        assertTrue(saved.content().contains("\"ITEM\""));
        assertEquals(1, layoutRepository.count());

        layoutService.save(checklistId, design(2));

        assertEquals(0, layoutRepository.count());
    }

    @Test
    void shouldRejectALayoutBasedOnAnOldRevision() {
        layoutService.save(checklistId, design(0, NAME_PIECE));

        assertThrows(PdfLayoutException.class, () -> layoutService.save(checklistId, design(0, NAME_PIECE)));
        assertThrows(PdfLayoutException.class, () -> layoutService.save(checklistId, design(0)));
        assertEquals(1, layoutService.find(checklistId).revision());
    }

    @Test
    void shouldRejectInvalidPieces() {
        List<String> invalid = List.of(
                piece("LIST_NAME", null, null, -1, 10, 50, 10),
                piece("LIST_NAME", null, null, 170, 10, 50, 10),
                piece("LIST_NAME", null, null, 10, 290, 50, 10),
                piece("LIST_NAME", null, null, 10, 10, 1, 10),
                piece("LIST_NAME", null, "X", 10, 10, 50, 10),
                piece("ITEM", "F", null, 10, 10, 50, 10),
                piece("HEADER", null, " ", 10, 10, 50, 10),
                piece("OTRA", null, null, 10, 10, 50, 10),
                NAME_PIECE.replace("\"page\":1", "\"page\":2"),
                NAME_PIECE.replace("\"page\":1", "\"page\":1,\"html\":\"<script>\""),
                "null");

        for (String piece : invalid) {
            assertThrows(PdfLayoutException.class, () -> layoutService.save(checklistId, design(0, piece)), piece);
        }
        for (String text : List.of("", "null", "{}", "[", "hola")) {
            assertThrows(PdfLayoutException.class,
                    () -> layoutService.save(checklistId, new PdfLayoutDTO(0, text)), text);
        }
        String[] tooMany = Collections.nCopies(PdfLayoutService.MAX_PIECES + 1, NAME_PIECE).toArray(String[]::new);
        assertThrows(PdfLayoutException.class, () -> layoutService.save(checklistId, design(0, tooMany)));
        assertEquals(0, layoutRepository.count());
    }

    @Test
    void shouldKeepTheLayoutWhenThePartDisappearsFromTheList() {
        layoutService.save(checklistId, design(0, piece("HEADER", null, "M", 10, 10, 90, 8)));
        ChecklistEditDTO content = checklistService.findContent(checklistId);
        content.getHeaders().clear();
        checklistService.update(checklistId, content);

        PdfLayoutDTO layout = layoutService.find(checklistId);
        layoutService.save(checklistId, layout);

        assertTrue(layoutService.find(checklistId).content().contains("\"HEADER\""));
        assertEquals(2, layoutService.findParts(checklistId).size());
    }

    @Test
    void shouldNotCreateALayoutForAnUnknownList() {
        assertThrows(ResourceNotFoundException.class, () -> layoutService.save(999999L, design(0, NAME_PIECE)));
    }

    @Test
    void shouldShowTheDesignerAndSaveFromTheScreen() throws Exception {
        String url = "/checklists/" + checklistId + "/pdf-layout";
        mockMvc.perform(get(url).with(user("rav").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-type=\"PHASE_TABLE\"")))
                .andExpect(content().string(containsString("Cinturones &quot;nuevos&quot; &lt;b&gt;")))
                .andExpect(content().string(not(containsString("nuevos\" <b>"))));

        mockMvc.perform(post(url).with(user("rav").roles("ADMIN")).with(csrf())
                        .param("revision", "0").param("content", design(0, NAME_PIECE).content()))
                .andExpect(redirectedUrl(url));
        mockMvc.perform(post(url).with(user("rav").roles("ADMIN")).with(csrf())
                        .param("revision", "0").param("content", design(0, NAME_PIECE).content()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Otra persona ha guardado")));

        assertEquals(1, layoutService.find(checklistId).revision());
    }

    @Test
    void shouldAnswerNotFoundForAnUnknownList() throws Exception {
        mockMvc.perform(get("/checklists/999999/pdf-layout").with(user("rav").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    private static PdfLayoutDTO design(int revision, String... pieces) {
        return new PdfLayoutDTO(revision, "[" + String.join(",", pieces) + "]");
    }

    private static String piece(String type, String phase, String code, int x, int y, int width, int height) {
        return "{\"type\":\"%s\",\"phase\":%s,\"code\":%s,\"page\":1,\"x\":%d,\"y\":%d,\"width\":%d,\"height\":%d}"
                .formatted(type, quoted(phase), quoted(code), x, y, width, height);
    }

    private static String quoted(String value) {
        return value == null ? null : "\"" + value + "\"";
    }
}
