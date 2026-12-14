package es.araujo.checktrans.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateRepository;
import es.araujo.checktrans.service.ChecklistService;
import es.araujo.checktrans.service.ChecklistTemplateService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
class ImportControllerTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChecklistTemplateService templateService;

    @Autowired
    private ChecklistService checklistService;

    @Autowired
    private ChecklistTemplateRepository templateRepository;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Test
    void shouldCreateTheExampleTemplate() throws Exception {
        String json = example("plantilla.json");

        ResultActions result = send("/api/templates", json);

        result.andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.code").value("CAMION"));
        Long id = templateRepository.findByCode("CAMION").orElseThrow().getId();
        ChecklistTemplateCreateDTO content = templateService.findContent(id);
        assertEquals(4, content.getHeaders().size());
        assertEquals(5, content.getPhases().get(0).getItems().size());
        assertEquals(4, content.getPhases().get(0).getElements().get(0).getCharacteristics().size());
        assertFalse(templateService.update(id, content));
    }

    @Test
    void shouldCreateTheExampleChecklistWithItsOwnContent() throws Exception {
        String json = example("lista.json");

        ResultActions result = send("/api/checklists", json);

        result.andExpect(status().isCreated()).andExpect(jsonPath("$.code").value("LST-CAMION"));
        Long id = checklistRepository.findAll().get(0).getId();
        ChecklistDTO created = checklistService.findById(id);
        ChecklistEditDTO content = checklistService.findContent(id);
        assertEquals(1, created.getVersionNumber());
        assertEquals(5, created.getItemCount());
        assertEquals(4, content.getHeaders().size());
        assertEquals(1, content.getPhases().get(0).getElements().size());
        assertFalse(checklistService.update(id, content));
    }

    @Test
    void shouldCreateAChecklistCopyingATemplate() throws Exception {
        send("/api/templates", example("plantilla.json"));
        String json = example("lista-desde-plantilla.json");

        ResultActions result = send("/api/checklists", json);

        result.andExpect(status().isCreated());
        ChecklistDTO created = checklistService.findById(checklistRepository.findAll().get(0).getId());
        assertEquals("Camión 12", created.getName());
        assertEquals(1, created.getTemplateVersionNumber());
        assertEquals(5, created.getItemCount());
    }

    @Test
    void shouldAnswerConflict_whenTheCodeExists() throws Exception {
        send("/api/templates", example("plantilla.json"));

        ResultActions result = send("/api/templates", example("plantilla.json"));

        result.andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ya existe una plantilla con el código 'CAMION'"));
    }

    @Test
    void shouldReportInvalidContentByField() throws Exception {
        String json = """
                {"code":"X","name":"X",
                 "headers":[{"code":"H","label":"H","headerType":"SELECT"}],
                 "phases":[{"code":"F","name":"F","items":[
                   {"code":"A","description":"A","itemType":"TIME"},
                   {"code":"B","description":"B","itemType":"SELECT","options":"Uno"}]}]}
                """;

        ResultActions result = send("/api/templates", json);

        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['headers[0].options']").exists())
                .andExpect(jsonPath("$.errors['phases[0].items[0].itemType']").exists())
                .andExpect(jsonPath("$.errors['phases[0].items[1].options']").exists());
        assertEquals(0, templateRepository.count());
    }

    @Test
    void shouldReportMissingFieldsAndNullLists() throws Exception {
        String json = """
                {"code":"X","phases":null}
                """;

        ResultActions result = send("/api/templates", json);

        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.phases").exists());
    }

    @Test
    void shouldRejectUnknownFields() throws Exception {
        String json = """
                {"code":"X","name":"X","phases":[{"code":"F","name":"F","itmes":[]}]}
                """;

        ResultActions result = send("/api/templates", json);

        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['phases[0].itmes']").exists());
    }

    @Test
    void shouldRejectTemplateCodeTogetherWithContent() throws Exception {
        String json = """
                {"code":"L","templateCode":"CAMION","phases":[{"code":"F","name":"F"}]}
                """;

        ResultActions result = send("/api/checklists", json);

        result.andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.templateCode").exists());
    }

    @Test
    void shouldAnswerNotFound_whenTheTemplateDoesNotExist() throws Exception {
        String json = """
                {"code":"L","templateCode":"NADA"}
                """;

        ResultActions result = send("/api/checklists", json);

        result.andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectContentThatIsNotJson() throws Exception {
        ResultActions result = mockMvc.perform(post("/api/templates").header(ApiKeyFilter.HEADER, API_KEY)
                .contentType(MediaType.TEXT_PLAIN).content("hola"));

        result.andExpect(status().isUnsupportedMediaType());
    }

    private ResultActions send(String url, String json) throws Exception {
        return mockMvc.perform(post(url).header(ApiKeyFilter.HEADER, API_KEY).contentType(MediaType.APPLICATION_JSON)
                .characterEncoding(StandardCharsets.UTF_8).content(json));
    }

    private static String example(String file) throws IOException {
        return Files.readString(Path.of("docs", "ejemplos", file));
    }
}
