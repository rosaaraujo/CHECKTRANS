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
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.service.ChecklistTemplateService;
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
class TemplateApiControllerTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChecklistTemplateService templateService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldListTheActiveTemplatesByCodeInPages() throws Exception {
        create("ZZ-C", "Remolque");
        create("ZZ-A", "Camión");
        create("ZZ-B", "Furgoneta");

        read("/api/templates?text=zz-&size=2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].code", contains("ZZ-A", "ZZ-B")))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items[0].version").value(1))
                .andExpect(jsonPath("$.items[0].content").doesNotExist());
        read("/api/templates?text=zz-&size=2&page=1")
                .andExpect(jsonPath("$.items[*].code", contains("ZZ-C")));
        read("/api/templates?text=zz-&page=9")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void shouldFindByCodeOrNameIgnoringCaseAndAccents() throws Exception {
        create("ZZ-A", "Camión cisterna");
        create("CISTERNA-ZZ", "Otra");

        read("/api/templates?text=CAMION CIS").andExpect(jsonPath("$.items[*].code", contains("ZZ-A")));
        read("/api/templates?text=cisterna")
                .andExpect(jsonPath("$.items[*].code", contains("CISTERNA-ZZ", "ZZ-A")));
        read("/api/templates?text=%").andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void shouldSeparateActiveAndInactiveTemplates() throws Exception {
        create("ZZ-A", "Activa");
        Long inactive = create("ZZ-B", "Desactivada");
        templateService.deactivate(inactive);

        read("/api/templates?text=zz-").andExpect(jsonPath("$.items[*].code", contains("ZZ-A")));
        read("/api/templates?text=zz-&active=false").andExpect(jsonPath("$.items[*].code", contains("ZZ-B")));
        read("/api/templates?text=zz-&active=all")
                .andExpect(jsonPath("$.items[*].code", contains("ZZ-A", "ZZ-B")));
        read("/api/templates/" + inactive)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void shouldReturnContentThatCreatesAnEqualTemplate() throws Exception {
        String json = Files.readString(Path.of("docs/ejemplos/plantilla.json"), StandardCharsets.UTF_8);
        Long original = send(json);

        ObjectNode content = (ObjectNode) body(read("/api/templates/" + original)).get("content");
        Long copy = send(content.put("code", "COPIA").toString());

        ObjectNode copied = (ObjectNode) body(read("/api/templates/" + copy)).get("content");
        assertEquals(content, copied);
        assertEquals(objectMapper.readTree(json).get("phases").size(), copied.get("phases").size());
    }

    @Test
    void shouldReturnTheCurrentVersion() throws Exception {
        Long id = create("ZZ-A", "Camión");
        ChecklistTemplateCreateDTO content = templateService.findContent(id);
        content.getPhases().get(0).setName("Cabina nueva");
        templateService.update(id, content);

        read("/api/templates/" + id)
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.url").value("/templates/" + id))
                .andExpect(jsonPath("$.content.phases[0].name").value("Cabina nueva"))
                .andExpect(jsonPath("$.content.phases[0].description").doesNotExist())
                .andExpect(jsonPath("$.content.baseVersionId").doesNotExist());
    }

    @Test
    void shouldExplainInvalidRequests() throws Exception {
        for (String name : new String[] {"size=0", "size=101", "page=-1", "page=2147483647", "page=x",
                "active=quiza"}) {
            read("/api/templates?" + name)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message")
                            .value("El valor de '" + name.split("=")[0] + "' no es válido"));
        }
        read("/api/templates/abc").andExpect(status().isBadRequest());
        read("/api/templates/999999").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe ninguna plantilla con el id 999999"));
        mockMvc.perform(get("/api/templates")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/templates/1")).andExpect(status().isUnauthorized());
    }

    private Long create(String code, String name) throws Exception {
        return send("""
                {"code":"%s","name":"%s","phases":[{"code":"F","name":"Cabina",
                 "items":[{"code":"A","description":"Luces","itemType":"YES_NO_NA"}]}]}
                """.formatted(code, name));
    }

    private Long send(String json) throws Exception {
        return body(mockMvc.perform(post("/api/templates").header(ApiKeyFilter.HEADER, API_KEY)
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
