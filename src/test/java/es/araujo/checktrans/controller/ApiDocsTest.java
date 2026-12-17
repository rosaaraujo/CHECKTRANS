package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.databind.node.ObjectNode;
import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.dto.CharacteristicDTO;
import es.araujo.checktrans.dto.ChecklistImportDTO;
import es.araujo.checktrans.dto.ChecklistPhaseCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateItemCreateDTO;
import es.araujo.checktrans.dto.ElementDTO;
import es.araujo.checktrans.dto.ExecutionCreateDTO;
import es.araujo.checktrans.dto.InspectionCompleteDTO;
import es.araujo.checktrans.dto.InspectionPatchDTO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ValueConstants;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiDocsTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private static final List<String> DOCS = List.of("/api-docs", "/api-docs/openapi.json",
            "/api-docs/ejemplo_n8n.json", "/webjars/swagger-ui/5.36.0/swagger-ui-bundle.js");

    private static final Set<String> INTERNAL_FIELDS = Set.of("baseVersionId");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    private JsonNode definition;

    @BeforeEach
    void readTheDefinition() throws Exception {
        definition = objectMapper.readTree(read("src/main/resources/api/openapi.json"));
    }

    @Test
    void shouldShowTheDocumentationOnlyToAdmins() throws Exception {
        for (String url : DOCS) {
            mockMvc.perform(get(url).with(user("a").roles("ADMIN"))).andExpect(status().isOk());
            mockMvc.perform(get(url).with(user("i").roles("INSPECTOR"))).andExpect(status().isForbidden());
            mockMvc.perform(get(url).with(user("v").roles("VIEWER"))).andExpect(status().isForbidden());
            mockMvc.perform(get(url).header(ApiKeyFilter.HEADER, API_KEY))
                    .andExpect(redirectedUrlPattern("**/login"));
        }
    }

    @Test
    void shouldOfferTheDefinitionWithTheAddressOfThisServer() throws Exception {
        mockMvc.perform(get("https://ejemplo.test:8443/api-docs/openapi.json").with(user("a").roles("ADMIN")))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"openapi.json\""))
                .andExpect(jsonPath("$.servers.length()").value(1))
                .andExpect(jsonPath("$.servers[0].url").value("https://ejemplo.test:8443"))
                .andExpect(jsonPath("$.paths.length()").value(definition.path("paths").size()));
    }

    @Test
    void shouldOfferTheSameN8nExampleAsTheDocumentation() throws Exception {
        JsonNode offered = objectMapper.readTree(read("src/main/resources/api/ejemplo_n8n.json"));

        assertEquals(objectMapper.readTree(read("docs/ejemplos/ejemplo_n8n.json")), offered);
        assertTrue(offered.toString().contains("PEGA_AQUI_LA_CLAVE_DE_LA_API"));
    }

    @Test
    void shouldDocumentEveryRouteWithItsParameters() {
        Map<String, Set<String>> documented = new TreeMap<>();
        definition.path("paths").fields().forEachRemaining(path -> path.getValue().fields()
                .forEachRemaining(operation -> {
                    Set<String> parameters = new TreeSet<>();
                    operation.getValue().path("parameters").forEach(parameter -> parameters.add(describe(
                            parameter.path("name").asText(), parameter.path("required").asBoolean(),
                            parameter.path("schema").path("default").asText(""))));
                    documented.put(operation.getKey().toUpperCase() + " " + path.getKey(), parameters);
                }));

        Map<String, Set<String>> actual = new TreeMap<>();
        requestMappingHandlerMapping.getHandlerMethods().forEach((mapping, method) -> mapping.getPatternValues()
                .stream()
                .filter(path -> path.startsWith("/api/"))
                .forEach(path -> mapping.getMethodsCondition().getMethods()
                        .forEach(verb -> actual.put(verb + " " + path, parameters(method)))));

        assertEquals(actual, documented);
    }

    @Test
    void shouldDocumentEveryFieldThatCanBeSent() {
        JsonNode schemas = definition.path("components").path("schemas");
        JsonNode inspection = schemas.path("InspectionSave").path("properties");
        Map<Class<?>, JsonNode> documented = new LinkedHashMap<>(Map.of(
                ElementDTO.class, schemas.path("Element"),
                CharacteristicDTO.class, schemas.path("Characteristic")));
        documented.putAll(Map.of(
                ChecklistTemplateCreateDTO.class, schemas.path("TemplateCreate"),
                ChecklistImportDTO.class, schemas.path("ChecklistCreate"),
                ChecklistTemplateHeaderCreateDTO.class, schemas.path("Header"),
                ChecklistPhaseCreateDTO.class, schemas.path("Phase"),
                ChecklistTemplateItemCreateDTO.class, schemas.path("Item"),
                ExecutionCreateDTO.class, schemas.path("ExecutionCreate"),
                InspectionPatchDTO.class, schemas.path("InspectionSave"),
                InspectionCompleteDTO.class, schemas.path("InspectionComplete"),
                InspectionPatchDTO.ItemPatch.class, inspection.path("items").path("additionalProperties"),
                InspectionPatchDTO.ElementPatch.class, inspection.path("elements").path("additionalProperties")));

        documented.forEach((type, schema) -> {
            Set<String> expected = new TreeSet<>();
            objectMapper.getDeserializationConfig()
                    .introspect(objectMapper.constructType(type))
                    .findProperties().stream()
                    .map(BeanPropertyDefinition::getName)
                    .filter(name -> schema.path("properties").has(name) || !INTERNAL_FIELDS.contains(name))
                    .forEach(expected::add);
            assertEquals(expected, names(schema.path("properties")), type.getSimpleName());
        });
    }

    @Test
    void shouldGiveExamplesThatFollowTheirSchema() {
        definition.path("paths").forEach(path -> path.forEach(operation -> {
            String name = operation.path("operationId").asText();
            check(operation.path("requestBody").path("content").path(JSON), name + " petici\u00f3n");
            operation.path("responses").fields().forEachRemaining(response ->
                    check(response.getValue().path("content").path(JSON), name + " " + response.getKey()));
        }));
    }

    @Test
    void shouldCompleteAJourneyWithTheDocumentedExamples() throws Exception {
        call("crearPlantilla", "/api/templates", example("/api/templates", "example"));
        JsonNode list = call("crearLista", "/api/checklists", example("/api/checklists", "copia"));
        call("crearLista", "/api/checklists", example("/api/checklists", "propia"));
        ObjectNode create = example("/api/crearEjecucion", "example");
        create.put("checklistId", list.path("id").asLong());
        long id = call("crearEjecucion", "/api/crearEjecucion", create).path("id").asLong();

        call("guardarInspeccion", "/api/guardarInspeccion", example("/api/guardarInspeccion", "example").put("id", id));
        JsonNode photo = verify("adjuntarFoto", mockMvc.perform(request(HttpMethod.POST,
                "/api/adjuntarFoto?id={id}&inspection=I-01&item=FOTO", id)
                .header(ApiKeyFilter.HEADER, API_KEY).contentType(MediaType.IMAGE_JPEG).content(jpeg())));
        JsonNode closed = call("completarInspeccion", "/api/completarInspeccion",
                example("/api/completarInspeccion", "example").put("id", id));

        assertEquals("COMPLETED", closed.path("status").asText());
        read("verEjecucion", "/api/verEjecucion?id=" + id);
        read("verFoto", photo.path("inspections").path(1).path("items").path(6).path("value").asText());
        read("descargarPdf", "/api/descargarPdf?id=" + id);
        read("descargarExcel", "/api/descargarExcel?ids=" + id);
        assertEquals(1, read("buscarEjecuciones", "/api/buscarEjecuciones?text=1234").path("totalElements").asInt());
        JsonNode templates = read("listarPlantillas", "/api/templates?text=camion");
        read("verPlantilla", "/api/templates/" + templates.path("items").path(0).path("id").asLong());
        read("listarListas", "/api/checklists");
        read("verLista", "/api/checklists/" + list.path("id").asLong());
    }

    @Test
    void shouldAnswerRoutingErrorsInJson() throws Exception {
        rejected("GET", "/api/noExiste", MediaType.TEXT_HTML, 404);
        rejected("POST", "/api", MediaType.ALL, 404);
        rejected("DELETE", "/api/templates", MediaType.TEXT_HTML, 405)
                .andExpect(header().string("Allow", containsString("POST")));
        rejected("GET", "/api/crearEjecucion", MediaType.TEXT_HTML, 405)
                .andExpect(header().string("Allow", "POST"));
        rejected("GET", "/api/templates", MediaType.TEXT_HTML, 406);
        rejected("GET", "/api/verFoto?id=1", MediaType.APPLICATION_JSON, 406)
                .andExpect(jsonPath("$.message").value(containsString("image/jpeg")));
    }

    @Test
    void shouldKeepTheErrorPagesOfTheScreens() throws Exception {
        String page = mockMvc.perform(get("/api-noExiste").accept(MediaType.TEXT_HTML)
                        .with(user("a").roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();

        assertTrue(page.contains("<html"));
    }

    private ResultActions rejected(String method, String url, MediaType accept, int status) throws Exception {
        return mockMvc.perform(request(HttpMethod.valueOf(method), url)
                        .header(ApiKeyFilter.HEADER, API_KEY).accept(accept))
                .andExpect(status().is(status))
                .andExpect(header().string("Content-Type", JSON))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.errors").isMap());
    }

    private JsonNode call(String operation, String url, JsonNode body) throws Exception {
        return verify(operation, mockMvc.perform(request(HttpMethod.POST, url)
                .header(ApiKeyFilter.HEADER, API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(body))));
    }

    private JsonNode read(String operation, String url) throws Exception {
        return verify(operation, mockMvc.perform(get(url).header(ApiKeyFilter.HEADER, API_KEY)));
    }

    private JsonNode verify(String operationId, ResultActions result) throws Exception {
        var response = result.andReturn().getResponse();
        JsonNode operation = definition.path("paths").findParents("operationId").stream()
                .filter(candidate -> operationId.equals(candidate.path("operationId").asText()))
                .findFirst().orElseThrow();
        assertTrue(response.getStatus() < 300, operationId + " " + response.getContentAsString(StandardCharsets.UTF_8));
        JsonNode documented = operation.path("responses").path(String.valueOf(response.getStatus()));
        assertFalse(documented.isMissingNode(), operationId + " " + response.getStatus());
        String type = response.getContentType();
        assertNotNull(type);
        JsonNode media = documented.path("content").path(type);
        assertFalse(media.isMissingNode(), operationId + " " + type);
        if (!JSON.equals(type)) {
            assertTrue(response.getContentAsByteArray().length > 0);
            return objectMapper.nullNode();
        }
        JsonNode body = objectMapper.readTree(response.getContentAsByteArray());
        conform(media.path("schema"), body, operationId);
        return body;
    }

    private ObjectNode example(String path, String name) {
        JsonNode content = definition.path("paths").path(path).path("post").path("requestBody").path("content")
                .path(JSON);
        return (content.has("examples") ? content.path("examples").path(name).path("value")
                : content.path(name)).deepCopy();
    }

    private void check(JsonNode media, String where) {
        if (media.has("example")) {
            conform(media.path("schema"), media.path("example"), where);
        }
        media.path("examples").forEach(example -> conform(media.path("schema"), example.path("value"), where));
    }

    private void conform(JsonNode schema, JsonNode value, String where) {
        if (schema.has("$ref")) {
            conform(definition.at(schema.path("$ref").asText().substring(1)), value, where);
            return;
        }
        if (value.isNull()) {
            assertTrue(schema.path("nullable").asBoolean(), where + " es null");
            return;
        }
        switch (schema.path("type").asText()) {
            case "object" -> {
                schema.path("required").forEach(name -> assertTrue(value.has(name.asText()),
                        where + " sin " + name.asText()));
                value.fields().forEachRemaining(field -> {
                    JsonNode property = schema.path("properties").has(field.getKey())
                            ? schema.path("properties").path(field.getKey())
                            : schema.path("additionalProperties");
                    assertTrue(property.isObject(), where + "." + field.getKey() + " sin documentar");
                    conform(property, field.getValue(), where + "." + field.getKey());
                });
            }
            case "array" -> {
                assertTrue(value.isArray(), where);
                value.forEach(element -> conform(schema.path("items"), element, where + "[]"));
            }
            case "string" -> {
                assertTrue(value.isTextual(), where);
                assertTrue(!schema.has("enum") || texts(schema.path("enum")).contains(value.asText()), where);
            }
            case "integer" -> assertTrue(value.isIntegralNumber(), where);
            case "number" -> assertTrue(value.isNumber(), where);
            case "boolean" -> assertTrue(value.isBoolean(), where);
            default -> throw new AssertionError(where + ": tipo sin documentar");
        }
    }

    private static Set<String> parameters(HandlerMethod method) {
        Set<String> parameters = new TreeSet<>();
        for (var parameter : method.getMethod().getParameters()) {
            RequestParam query = parameter.getAnnotation(RequestParam.class);
            if (query != null) {
                boolean optional = !ValueConstants.DEFAULT_NONE.equals(query.defaultValue());
                parameters.add(describe(query.value().isEmpty() ? parameter.getName() : query.value(),
                        query.required() && !optional, optional ? query.defaultValue() : ""));
            } else if (parameter.isAnnotationPresent(PathVariable.class)) {
                parameters.add(describe(parameter.getName(), true, ""));
            }
        }
        return parameters;
    }

    private static String describe(String name, boolean required, String defaultValue) {
        return name + (required ? " obligatorio" : "") + (defaultValue.isEmpty() ? "" : "=" + defaultValue);
    }

    private static Set<String> names(JsonNode object) {
        Set<String> names = new TreeSet<>();
        object.fieldNames().forEachRemaining(names::add);
        return names;
    }

    private static Set<String> texts(JsonNode array) {
        Set<String> texts = new TreeSet<>();
        array.forEach(text -> texts.add(text.asText()));
        return texts;
    }

    private static String read(String file) throws Exception {
        return Files.readString(Path.of(file));
    }

    private static byte[] jpeg() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB), "jpg", output);
        return output.toByteArray();
    }
}
