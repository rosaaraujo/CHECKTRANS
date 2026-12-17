package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.contains;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.service.ChecklistService;
import java.net.URI;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ChecklistApiControllerTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChecklistService checklistService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldListTheChecklistsByCodeInPages() throws Exception {
        create("ZZ-C", "Remolque");
        create("ZZ-A", "Camión cisterna");
        create("ZZ-B", "Furgoneta");

        read("/api/checklists?text=zz-&size=2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].code", contains("ZZ-A", "ZZ-B")))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items[0].version").value(1))
                .andExpect(jsonPath("$.items[0].headerCount").value(2))
                .andExpect(jsonPath("$.items[0].phaseCount").value(1))
                .andExpect(jsonPath("$.items[0].itemCount").value(1))
                .andExpect(jsonPath("$.items[0].template").doesNotExist())
                .andExpect(jsonPath("$.items[0].content").doesNotExist());
        read("/api/checklists?text=zz-&size=2&page=1").andExpect(jsonPath("$.items[*].code", contains("ZZ-C")));
        read("/api/checklists?text=CAMION CIS").andExpect(jsonPath("$.items[*].code", contains("ZZ-A")));
        read("/api/checklists?text=%").andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void shouldReturnContentThatCreatesAnEqualChecklist() throws Exception {
        Long original = send("/api/checklists",
                Files.readString(Path.of("docs/ejemplos/lista.json"), StandardCharsets.UTF_8));

        ObjectNode content = (ObjectNode) body(read("/api/checklists/" + original)).get("content");
        Long copy = send("/api/checklists", content.put("code", "COPIA").toString());

        assertEquals(content, body(read("/api/checklists/" + copy)).get("content"));
    }

    @Test
    void shouldShowTheTemplateItWasCopiedFrom() throws Exception {
        Long template = send("/api/templates",
                Files.readString(Path.of("docs/ejemplos/plantilla.json"), StandardCharsets.UTF_8));
        Long id = send("/api/checklists", "{\"code\":\"ZZ-A\",\"templateCode\":\"CAMION\"}");

        JsonNode list = body(read("/api/checklists/" + id));
        JsonNode origin = body(read("/api/templates/" + template));

        assertEquals(template, list.get("template").get("id").asLong());
        assertEquals(1, list.get("template").get("version").asInt());
        assertEquals(origin.get("content").get("headers"), list.get("content").get("headers"));
        assertEquals(origin.get("content").get("phases"), list.get("content").get("phases"));
    }

    @Test
    void shouldGiveEverythingNeededToStartAnExecution() throws Exception {
        Long id = create("ZZ-A", "Camión");
        ObjectNode headers = objectMapper.createObjectNode();
        for (JsonNode header : body(read("/api/checklists/" + id)).get("content").get("headers")) {
            headers.put(header.get("code").asText(), "SELECT".equals(header.get("headerType").asText())
                    ? header.get("options").asText().split("\n")[1] : "1234ABC");
        }
        ObjectNode request = objectMapper.createObjectNode().put("checklistId", id).put("inspector", "Ana");
        request.set("headers", headers);

        Long execution = send("/api/crearEjecucion", request.toString());

        read("/api/verEjecucion?id=" + execution)
                .andExpect(jsonPath("$.checklist.version").value(1))
                .andExpect(jsonPath("$.inspections[0].headers[1].value").value("Tarde"));
    }

    @Test
    void shouldReturnTheCurrentVersion() throws Exception {
        Long id = create("ZZ-A", "Camión");
        ChecklistEditDTO content = checklistService.findContent(id);
        content.getPhases().get(0).setName("Cabina nueva");
        checklistService.update(id, content);

        read("/api/checklists/" + id)
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.url").value("/checklists/" + id))
                .andExpect(jsonPath("$.content.phases[0].name").value("Cabina nueva"))
                .andExpect(jsonPath("$.content.baseVersionId").doesNotExist());
    }

    @Test
    void shouldShowAChecklistWithoutContent() throws Exception {
        Long id = send("/api/checklists", "{\"code\":\"ZZ-A\",\"name\":\"Vacía\"}");

        read("/api/checklists/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemCount").value(0))
                .andExpect(jsonPath("$.content.headers").isEmpty())
                .andExpect(jsonPath("$.content.phases").isEmpty());
    }

    @Test
    void shouldExplainInvalidRequests() throws Exception {
        read("/api/checklists?size=101").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El valor de 'size' no es válido"));
        read("/api/checklists?page=-1").andExpect(status().isBadRequest());
        read("/api/checklists/abc").andExpect(status().isBadRequest());
        read("/api/checklists/999999").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe ninguna lista con el id 999999"));
        mockMvc.perform(get("/api/checklists")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/checklists/1")).andExpect(status().isUnauthorized());
    }

    private Long create(String code, String name) throws Exception {
        return send("/api/checklists", """
                {"code":"%s","name":"%s","headers":[
                 {"code":"MAT","label":"Matrícula","headerType":"TEXT","required":true},
                 {"code":"TUR","label":"Turno","headerType":"SELECT","options":"Mañana\\nTarde","required":true}],
                 "phases":[{"code":"F","name":"Cabina",
                 "items":[{"code":"A","description":"Luces","itemType":"YES_NO_NA"}]}]}
                """.formatted(code, name));
    }

    private Long send(String url, String json) throws Exception {
        return body(mockMvc.perform(post(url).header(ApiKeyFilter.HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8)
                        .content(json))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private ResultActions read(String url) throws Exception {
        return mockMvc.perform(get(URI.create(url.replace("%", "%25").replace(" ", "%20")))
                .header(ApiKeyFilter.HEADER, API_KEY));
    }

    private JsonNode body(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
