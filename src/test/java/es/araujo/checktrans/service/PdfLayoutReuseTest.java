package es.araujo.checktrans.service;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.domain.enums.PdfPieceType;
import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.dto.ChecklistTemplateItemCreateDTO;
import es.araujo.checktrans.dto.PdfLayoutChangesDTO;
import es.araujo.checktrans.dto.PdfLayoutCopyDTO;
import es.araujo.checktrans.dto.PdfLayoutDTO;
import es.araujo.checktrans.dto.PdfLayoutSourceDTO;
import es.araujo.checktrans.dto.PdfPieceDTO;
import es.araujo.checktrans.exception.PdfLayoutException;
import es.araujo.checktrans.repository.ChecklistRepository;
import jakarta.persistence.EntityManager;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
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
class PdfLayoutReuseTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PdfLayoutService layoutService;

    @Autowired
    private PdfLayoutCopyService copyService;

    @Autowired
    private PdfLayoutChangeService changeService;

    @Autowired
    private ChecklistService checklistService;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Autowired
    private EntityManager entityManager;

    private Long source;

    private Long target;

    @BeforeEach
    void createChecklists() throws Exception {
        source = create("""
                {"code":"LC-1","name":"Camiones","headers":[{"code":"M","label":"Matricula","headerType":"TEXT"},
                  {"code":"C","label":"Conductor","headerType":"TEXT"}],
                 "phases":[{"code":"F","name":"Cabina","items":[
                  {"code":"A","description":"Cinturones","itemType":"YES_NO_NA"},
                  {"code":"B","description":"Luces","itemType":"YES_NO_NA"}]}]}
                """);
        target = create("""
                {"code":"LC-2","name":"Furgonetas","headers":[{"code":"M","label":"Placa","headerType":"TEXT"}],
                 "phases":[{"code":"F","name":"Interior","items":[
                  {"code":"A","description":"Asientos","itemType":"YES_NO_NA"}]}]}
                """);
    }

    @Test
    void shouldCopyOnlyThePartsWithTheSameCodeAndTheFixedPieces() throws Exception {
        String image = layoutService.addImage(source, png()).id().toString();
        save(source, piece("HEADER", null, "M", 10), piece("HEADER", null, "C", 20),
                piece("PHASE_TABLE", "F", null, 30), piece("ITEM", "F", "B", 40), piece("IMAGE", null, image, 50),
                piece("LINE", null, null, 60));

        PdfLayoutCopyDTO copy = copyService.copy(target, source);

        assertEquals(4, copy.copied());
        assertEquals(2, copy.discarded());
        assertEquals(0, layoutService.find(target).revision());
        layoutService.save(target, copy.layout());
        List<PdfPieceDTO> pieces = layoutService.findPieces(target);
        assertEquals(List.of(PdfPieceType.HEADER, PdfPieceType.PHASE_TABLE, PdfPieceType.IMAGE, PdfPieceType.LINE),
                pieces.stream().map(PdfPieceDTO::type).toList());
        String copiedImage = pieces.get(2).code();
        assertNotEquals(image, copiedImage);
        assertArrayEquals(layoutService.findImage(source, Long.valueOf(image)),
                layoutService.findImage(target, Long.valueOf(copiedImage)));
    }

    @Test
    void shouldOfferOnlyOtherListsWithADesign() {
        assertTrue(copyService.findSources(target).isEmpty());
        assertThrows(PdfLayoutException.class, () -> copyService.copy(target, source));

        save(source, piece("LIST_NAME", null, null, 10));

        assertEquals(List.of(new PdfLayoutSourceDTO(source, "LC-1", "Camiones")), copyService.findSources(target));
        assertTrue(copyService.findSources(source).isEmpty());
        assertThrows(PdfLayoutException.class, () -> copyService.copy(source, source));
    }

    @Test
    void shouldShowTheCopyWithoutSavingItAndOnlyToAdministrators() throws Exception {
        save(source, piece("HEADER", null, "M", 10), piece("HEADER", null, "C", 20));
        String url = "/checklists/" + target + "/pdf-layout/copy";

        mockMvc.perform(post(url).param("sourceId", source.toString()).with(user("a").roles("ADMIN")).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-layout-unsaved")))
                .andExpect(content().string(containsString("LC-1 - Camiones")));
        mockMvc.perform(post(url).param("sourceId", "999999").with(user("a").roles("ADMIN")).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("no tiene diseño que copiar")));
        mockMvc.perform(post(url).param("sourceId", source.toString()).with(user("i").roles("INSPECTOR")).with(csrf()))
                .andExpect(status().isForbidden());

        assertEquals("[]", layoutService.find(target).content());
    }

    @Test
    void shouldTellWhatChangedSinceTheDesignWasSaved() throws Exception {
        save(source, piece("HEADER", null, "C", 10), piece("ITEM", "F", "A", 20));
        assertTrue(changeService.find(source).isEmpty());
        change(source, content -> {
            content.getHeaders().remove(1);
            content.getPhases().get(0).getItems().add(item("N", "Extintor"));
        });

        PdfLayoutChangesDTO changes = changeService.find(source).orElseThrow();

        assertEquals(1, changes.designedVersion());
        assertEquals(2, changes.currentVersion());
        assertEquals(List.of("Extintor · Cabina"), changes.newNames());
        assertEquals(List.of("Conductor"), changes.missingNames());
        mockMvc.perform(get("/checklists/" + source).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Revisar el dise")));
        mockMvc.perform(get("/checklists/" + source).with(user("c").roles("VIEWER")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Revisar el dise"))));
        mockMvc.perform(get("/checklists/" + source + "/pdf-layout").with(user("a").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("layout-new")));

        layoutService.save(source, layoutService.find(source));

        assertTrue(changeService.find(source).isEmpty());
    }

    @Test
    void shouldNotWarnWhenThePlacedTableAlreadyIncludesTheNewItem() {
        save(source, piece("PHASE_TABLE", "F", null, 10));

        change(source, content -> content.getPhases().get(0).getItems().add(item("N", "Extintor")));

        assertTrue(changeService.find(source).isEmpty());
    }

    @Test
    void shouldNameANewPhaseOnlyOnce() {
        save(target, piece("PHASE_TABLE", "F", null, 10));
        var phase = checklistService.findContent(source).getPhases().get(0);
        phase.setCode("MOT");
        phase.setName("Motor");

        change(target, content -> content.getPhases().add(phase));

        assertEquals(List.of("Fase Motor"), changeService.find(target).orElseThrow().newNames());
    }

    private void change(Long checklistId, Consumer<ChecklistEditDTO> change) {
        ChecklistEditDTO content = checklistService.findContent(checklistId);
        change.accept(content);
        checklistService.update(checklistId, content);
        entityManager.flush();
        entityManager.clear();
    }

    private static ChecklistTemplateItemCreateDTO item(String code, String description) {
        ChecklistTemplateItemCreateDTO item = new ChecklistTemplateItemCreateDTO();
        item.setCode(code);
        item.setDescription(description);
        item.setItemType("YES_NO_NA");
        return item;
    }

    private Long create(String json) throws Exception {
        mockMvc.perform(post("/api/checklists").header(ApiKeyFilter.HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8)
                        .content(json))
                .andExpect(status().isCreated());
        return checklistRepository.findAll().stream().mapToLong(c -> c.getId()).max().orElseThrow();
    }

    private void save(Long checklistId, String... pieces) {
        layoutService.save(checklistId, new PdfLayoutDTO(0, "[" + String.join(",", pieces) + "]"));
    }

    private static String piece(String type, String phase, String code, int y) {
        return "{\"type\":\"%s\",\"phase\":%s,\"code\":%s,\"page\":1,\"x\":10,\"y\":%d,\"width\":60,\"height\":8}"
                .formatted(type, quoted(phase), quoted(code), y);
    }

    private static String quoted(String value) {
        return value == null ? null : "\"" + value + "\"";
    }

    private static byte[] png() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(40, 20, BufferedImage.TYPE_INT_ARGB), "png", output);
        return output.toByteArray();
    }
}
