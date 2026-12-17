package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.domain.ChecklistExecutionPhoto;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.repository.ChecklistExecutionPhotoRepository;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.service.ChecklistExecutionService;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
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
class InspectionApiTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    private static final String COMPLETE_ITEMS = """
            "inspector":"Ana","items":{"SN":{"value":"SI"},"TXT":{"value":"ok"}},
            "elements":{"Extintor":{"quantity":1,"units":[{"Serie":"A1"}]}}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ChecklistExecutionRepository executionRepository;

    @Autowired
    private ChecklistExecutionPhotoRepository photoRepository;

    @Autowired
    private ChecklistExecutionService executionService;

    private Long id;

    @BeforeEach
    void startAnExecution() throws Exception {
        Long checklistId = json(send("/api/checklists", """
                {"code":"CAM","name":"Camión","headers":[
                 {"code":"MAT","label":"Matrícula","headerType":"TEXT","required":true}],
                 "phases":[{"code":"F1","name":"Cabina","items":[
                  {"code":"SN","description":"Luces","itemType":"YES_NO_NA","required":true},
                  {"code":"TXT","description":"Estado","itemType":"TEXT"},
                  {"code":"NUM","description":"Presión","itemType":"NUMBER","required":false},
                  {"code":"FEC","description":"Revisión","itemType":"DATE","required":false},
                  {"code":"SEL","description":"Turno","itemType":"SELECT","options":"Día-Noche","required":false},
                  {"code":"GPS","description":"Lugar","itemType":"GPS","required":false},
                  {"code":"FOT","description":"Frontal","itemType":"PHOTO","required":false}],
                  "elements":[{"name":"Extintor","characteristics":[
                   {"name":"Serie","type":"TEXT","required":true},
                   {"name":"Caducidad","type":"DATE"}]}]},
                 {"code":"F2","name":"Carga","items":[
                  {"code":"SN","description":"Amarres","itemType":"YES_NO_NA"}]}]}
                """)).get("id").asLong();
        id = json(send("/api/crearEjecucion", "{\"checklistId\":" + checklistId
                + ",\"inspector\":\"Ana\",\"headers\":{\"MAT\":\"1234ABC\"}}")).get("id").asLong();
    }

    @Test
    void shouldSaveEveryKindOfAnswer() throws Exception {
        save("I-01", """
                "inspector":"Luis","observations":"Muelle 3","date":"2026-12-17T10:30:00",
                "items":{"SN":{"value":"NO","observations":"Rota"},"TXT":{"value":"bien"},"NUM":{"value":8.5},
                 "FEC":{"value":"2026-12-01"},"SEL":{"value":"Noche"},
                 "GPS":{"location":{"latitude":42.231,"longitude":-8.712,"accuracy":12.4}}},
                "elements":{"Extintor":{"quantity":2,"units":[{"Serie":"A1"},{"Serie":"A2","Caducidad":"2027-05-01"}]}}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.inspections[1].status").value("CURRENT"))
                .andExpect(jsonPath("$.inspections[1].inspector").value("Luis"))
                .andExpect(jsonPath("$.inspections[1].observations").value("Muelle 3"))
                .andExpect(jsonPath("$.inspections[1].date").value("2026-12-17T10:30:00"))
                .andExpect(jsonPath("$.inspections[1].items[0].value").value("NO"))
                .andExpect(jsonPath("$.inspections[1].items[0].observations").value("Rota"))
                .andExpect(jsonPath("$.inspections[1].items[2].value").value("8.5"))
                .andExpect(jsonPath("$.inspections[1].items[3].value").value("2026-12-01"))
                .andExpect(jsonPath("$.inspections[1].items[4].value").value("Noche"))
                .andExpect(jsonPath("$.inspections[1].items[5].value").value("42.231000,-8.712000,12"))
                .andExpect(jsonPath("$.inspections[1].elements[0].quantity").value(2))
                .andExpect(jsonPath("$.inspections[1].elements[0].units[1].Caducidad").value("2027-05-01"));
    }

    @Test
    void shouldChangeOnlyWhatIsSentAndClearNulls() throws Exception {
        save("I-01", """
                "inspector":"Luis","observations":"Nota","items":{"SN":{"value":"NO","observations":"Rota"},
                 "TXT":{"value":"bien"},"GPS":{"location":{"latitude":1,"longitude":2,"accuracy":3}}},
                "elements":{"Extintor":{"quantity":2,"units":[{"Serie":"A1"},{"Serie":"A2"}]}}
                """).andExpect(status().isOk());

        save("I-01", """
                "observations":null,"items":{"SN":{"value":"SI"},"TXT":{"value":null},"GPS":{"location":null}},
                "elements":{"Extintor":{"units":[{"Caducidad":"2027-01-01"}]}}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inspections[1].inspector").value("Luis"))
                .andExpect(jsonPath("$.inspections[1].observations").value(nullValue()))
                .andExpect(jsonPath("$.inspections[1].items[0].value").value("SI"))
                .andExpect(jsonPath("$.inspections[1].items[0].observations").value("Rota"))
                .andExpect(jsonPath("$.inspections[1].items[1].value").value(nullValue()))
                .andExpect(jsonPath("$.inspections[1].items[5].value").value(nullValue()))
                .andExpect(jsonPath("$.inspections[1].elements[0].units[0].Serie").value("A1"))
                .andExpect(jsonPath("$.inspections[1].elements[0].units[0].Caducidad").value("2027-01-01"))
                .andExpect(jsonPath("$.inspections[1].elements[0].units[1].Serie").value("A2"));
    }

    @Test
    void shouldRejectInvalidDataWithoutSavingAnything() throws Exception {
        for (String body : new String[] {
                "\"items\":{\"TXT\":{\"value\":\"x\"},\"OTRO\":{\"value\":\"x\"}}",
                "\"items\":{\"TXT\":{\"value\":\"x\"},\"SN\":{\"value\":\"QUIZA\"}}",
                "\"items\":{\"TXT\":{\"value\":\"x\"},\"NUM\":{\"value\":\"mucho\"}}",
                "\"items\":{\"TXT\":{\"value\":\"x\"},\"SEL\":{\"value\":\"Tarde\"}}",
                "\"items\":{\"TXT\":{\"value\":\"x\"},\"FOT\":{\"value\":\"5\"}}",
                "\"items\":{\"TXT\":{\"value\":\"x\"},\"GPS\":{\"value\":\"1,2,3\"}}",
                "\"items\":{\"SN\":{\"location\":{\"latitude\":1,\"longitude\":2,\"accuracy\":3}}}",
                "\"items\":{\"TXT\":null}",
                "\"items\":{\"TXT\":{\"valor\":\"x\"}}",
                "\"headers\":{\"MAT\":\"9\"}",
                "\"date\":\"ayer\"",
                "\"date\":\"+999999999-01-01T00:00:00\"",
                "\"items\":{\"TXT\":{\"value\":\"a\\u0000b\"}}",
                "\"inspector\":\"" + "a".repeat(101) + "\"",
                "\"elements\":{\"Otro\":{\"quantity\":1}}",
                "\"elements\":{\"Extintor\":{\"quantity\":101}}",
                "\"elements\":{\"Extintor\":{\"quantity\":1,\"units\":[{},{}]}}",
                "\"elements\":{\"Extintor\":{\"units\":[{\"Serie\":\"A\"}]}}",
                "\"elements\":{\"Extintor\":{\"quantity\":1,\"units\":[{\"Otra\":\"A\"}]}}"}) {
            save("I-01", body).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").isNotEmpty());
        }
        view().andExpect(jsonPath("$.inspections[1].items[1].value").value(nullValue()))
                .andExpect(jsonPath("$.inspections[1].elements[0].quantity").value(nullValue()));
        save("I-01", "\"items\":{\"OTRO\":{\"value\":\"x\"}}")
                .andExpect(jsonPath("$.message").value(containsString("OTRO")));
        send("/api/guardarInspeccion", "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").isNotEmpty())
                .andExpect(jsonPath("$.errors.inspection").isNotEmpty());
    }

    @Test
    void shouldCompleteTheExecutionFromStartToEnd() throws Exception {
        complete("I-01").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Luces")));
        save("I-01", COMPLETE_ITEMS).andExpect(status().isOk());

        complete("I-01").andExpect(status().isOk())
                .andExpect(jsonPath("$.inspections[1].status").value("COMPLETED"))
                .andExpect(jsonPath("$.inspections[1].date").isNotEmpty())
                .andExpect(jsonPath("$.inspections[2].status").value("CURRENT"));
        save("I-02", "\"inspector\":\"Eva\",\"items\":{\"SN\":{\"value\":\"NA\"}}").andExpect(status().isOk());
        complete("I-02").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.endDateTime").isNotEmpty());

        complete("I-02").andExpect(status().isConflict());
        save("I-02", "\"observations\":\"x\"").andExpect(status().isConflict());
        assertEquals("api", executionRepository.findById(id).orElseThrow().getPhases().get(1).getCompletedBy());
    }

    @Test
    void shouldOnlyTouchTheCurrentInspection() throws Exception {
        save("I-01", COMPLETE_ITEMS).andExpect(status().isOk());
        complete("I-01").andExpect(status().isOk());

        complete("I-01").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("I-02")));
        save("I-00", "\"headers\":{\"MAT\":\"9\"}").andExpect(status().isConflict());
        save("I-09", "\"observations\":\"x\"").andExpect(status().isNotFound());
        send("/api/completarInspeccion", "{\"id\":999999,\"inspection\":\"I-01\"}").andExpect(status().isNotFound());
        view().andExpect(jsonPath("$.inspections[2].status").value("CURRENT"));
    }

    @Test
    void shouldCorrectTheHeadersOfAReopenedInspection() throws Exception {
        executionService.reopen(id);

        save("I-00", "\"headers\":{\"MAT\":\"9999ZZZ\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.inspections[0].headers[0].value").value("9999ZZZ"))
                .andExpect(jsonPath("$.inspections[0].inspector").value("Ana"));
        save("I-00", "\"headers\":{\"OTRA\":\"1\"}").andExpect(status().isBadRequest());
    }

    @Test
    void shouldDetectThatTheExecutionHasChanged() throws Exception {
        String read = json(view()).get("updatedAt").asText();
        String saved = json(save("I-01", "\"updatedAt\":\"" + read + "\",\"observations\":\"uno\"")
                .andExpect(status().isOk())).get("updatedAt").asText();

        save("I-01", "\"updatedAt\":\"" + read + "\",\"observations\":\"dos\"").andExpect(status().isConflict());
        send("/api/completarInspeccion", "{\"id\":" + id + ",\"inspection\":\"I-01\",\"updatedAt\":\"" + read + "\"}")
                .andExpect(status().isConflict());
        save("I-01", "\"updatedAt\":\"" + saved + "\",\"observations\":\"tres\"").andExpect(status().isOk())
                .andExpect(jsonPath("$.inspections[1].observations").value("tres"));
    }

    @Test
    void shouldAttachReplaceAndRemoveThePhoto() throws Exception {
        byte[] jpeg = image("jpg");

        String url = json(photo("FOT", jpeg, "image/jpeg").andExpect(status().isOk())
                .andExpect(jsonPath("$.inspections[1].items[6].value").value(startsWith("/api/verFoto?id="))))
                .at("/inspections/1/items/6/value").asText();
        mockMvc.perform(get(url).header(ApiKeyFilter.HEADER, API_KEY)).andExpect(content().bytes(jpeg));
        photo("FOT", jpeg, "image/jpeg").andExpect(status().isOk());
        assertEquals(1, photoRepository.count());

        save("I-01", "\"items\":{\"FOT\":{\"observations\":\"Golpe\"}}").andExpect(status().isOk())
                .andExpect(jsonPath("$.inspections[1].items[6].value").isNotEmpty());
        save("I-01", "\"items\":{\"FOT\":{\"value\":null}}").andExpect(status().isOk())
                .andExpect(jsonPath("$.inspections[1].items[6].value").value(nullValue()))
                .andExpect(jsonPath("$.inspections[1].items[6].observations").value("Golpe"));
        assertEquals(0, photoRepository.count());
    }

    @Test
    void shouldRejectInvalidPhotos() throws Exception {
        photo("FOT", image("png"), "image/jpeg").andExpect(status().isBadRequest());
        photo("FOT", new byte[0], "image/jpeg").andExpect(status().isBadRequest());
        photo("FOT", new byte[ChecklistExecutionPhoto.MAX_BYTES + 10], "image/jpeg").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("5 MB")));
        photo("TXT", image("jpg"), "image/jpeg").andExpect(status().isBadRequest());
        photo("NADA", image("jpg"), "image/jpeg").andExpect(status().isBadRequest());
        photo("FOT", image("png"), "image/png").andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value(containsString("image/jpeg")));
        assertEquals(0, photoRepository.count());
    }

    @Test
    void shouldRequireTheKey() throws Exception {
        for (String url : new String[] {"/api/guardarInspeccion", "/api/completarInspeccion", "/api/adjuntarFoto"}) {
            mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isUnauthorized());
        }
        assertEquals(ExecutionStatus.IN_PROGRESS, executionRepository.findById(id).orElseThrow().getStatus());
    }

    private static byte[] image(String format) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(80, 60, BufferedImage.TYPE_INT_RGB), format, output);
        return output.toByteArray();
    }

    private ResultActions save(String inspection, String fields) throws Exception {
        return send("/api/guardarInspeccion",
                "{\"id\":" + id + ",\"inspection\":\"" + inspection + "\"," + fields + "}");
    }

    private ResultActions complete(String inspection) throws Exception {
        return send("/api/completarInspeccion", "{\"id\":" + id + ",\"inspection\":\"" + inspection + "\"}");
    }

    private ResultActions photo(String item, byte[] content, String type) throws Exception {
        return mockMvc.perform(post("/api/adjuntarFoto").header(ApiKeyFilter.HEADER, API_KEY)
                .queryParam("id", id.toString()).queryParam("inspection", "I-01").queryParam("item", item)
                .contentType(type).content(content));
    }

    private ResultActions view() throws Exception {
        return mockMvc.perform(get("/api/verEjecucion").header(ApiKeyFilter.HEADER, API_KEY)
                .param("id", id.toString()));
    }

    private ResultActions send(String url, String body) throws Exception {
        return mockMvc.perform(post(url).header(ApiKeyFilter.HEADER, API_KEY)
                .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8).content(body));
    }

    private JsonNode json(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
