package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ExecutionSaveDTO;
import es.araujo.checktrans.exception.ExecutionClosedException;
import es.araujo.checktrans.exception.InspectionRejectedException;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.service.ChecklistExecutionService;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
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
class LocationItemTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChecklistExecutionService executionService;

    @Autowired
    private ChecklistRepository checklistRepository;

    private Long executionId;
    private Long inspectionId;
    private Long itemId;
    private Long textItemId;

    @BeforeEach
    void startExecution() throws Exception {
        String json = """
                {"code":"GPS","name":"Con GPS","phases":[{"code":"F","name":"Cabina","items":[
                  {"code":"A","description":"Lugar","itemType":"GPS","required":true,"options":"x-y"},
                  {"code":"B","description":"Nota","itemType":"TEXT"}]}]}
                """;
        mockMvc.perform(post("/api/checklists").header(ApiKeyFilter.HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8)
                        .content(json))
                .andExpect(status().isCreated());
        ChecklistExecutionDTO execution =
                executionService.startExecution(checklistRepository.findAll().get(0).getId());
        executionId = execution.getId();
        inspectionId = execution.getPhases().get(0).getId();
        itemId = execution.getPhases().get(0).getItems().get(0).getId();
        textItemId = execution.getPhases().get(0).getItems().get(1).getId();
    }

    @Test
    void shouldSaveRepeatAndRemoveTheLocation() {
        executionService.saveLocation(executionId, inspectionId, itemId, 40.416775, -3.70379, 12.4);
        assertEquals("40.416775,-3.703790,12", value());

        executionService.saveLocation(executionId, inspectionId, itemId, -34.6, 58.4, 5);

        assertEquals("-34.600000,58.400000,5", value());
        executionService.removeLocation(executionId, inspectionId, itemId);
        assertNull(value());
    }

    @Test
    void shouldIgnoreATypedValueWhenTheInspectionIsSaved() {
        executionService.saveInspection(executionId, inspectionId, save("1,1,1"));
        assertNull(value());
        executionService.saveLocation(executionId, inspectionId, itemId, 1, 2, 3);

        executionService.saveInspection(executionId, inspectionId, save(null));

        assertEquals("1.000000,2.000000,3", value());
    }

    @Test
    void shouldRequireTheLocationToCompleteAndThenCloseIt() {
        executionService.saveInspection(executionId, inspectionId, save(null));
        assertThrows(InspectionRejectedException.class,
                () -> executionService.completeInspection(executionId, inspectionId));
        executionService.saveLocation(executionId, inspectionId, itemId, 1, 2, 3);

        executionService.completeInspection(executionId, inspectionId);

        assertThrows(ExecutionClosedException.class,
                () -> executionService.removeLocation(executionId, inspectionId, itemId));
    }

    @Test
    void shouldRejectImpossibleCoordinatesAndOtherItems() {
        for (double[] location : new double[][] {{91, 0, 1}, {0, 181, 1}, {0, 0, -1}, {Double.NaN, 0, 1}}) {
            assertThrows(InspectionRejectedException.class, () -> executionService.saveLocation(
                    executionId, inspectionId, itemId, location[0], location[1], location[2]));
        }
        assertThrows(InspectionRejectedException.class,
                () -> executionService.saveLocation(executionId, inspectionId, textItemId, 1, 2, 3));
    }

    @Test
    void shouldSaveFromTheScreenAndShowItThereAndInTheApi() throws Exception {
        String url = "/executions/" + executionId + "/inspections/" + inspectionId + "/items/" + itemId + "/location";

        mockMvc.perform(post(url).param("latitude", "40.5").param("longitude", "-3.5").param("accuracy", "8")
                        .with(csrf()).with(user("v").roles("VIEWER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url).param("latitude", "40.5").param("longitude", "-3.5").param("accuracy", "8")
                        .with(csrf()).with(user("i").roles("INSPECTOR")))
                .andExpect(jsonPath("$.value").value("40.500000,-3.500000,8"));

        mockMvc.perform(get("/executions/" + executionId).with(user("v").roles("VIEWER")))
                .andExpect(content().string(containsString("40.500000, -3.500000")))
                .andExpect(content().string(containsString("mlat=40.500000")));
        mockMvc.perform(get("/api/verEjecucion").param("id", executionId.toString())
                        .header(ApiKeyFilter.HEADER, API_KEY))
                .andExpect(jsonPath("$.inspections[0].items[0].value").value("40.500000,-3.500000,8"));
        mockMvc.perform(post(url + "/delete").with(csrf()).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        assertNull(value());
    }

    private String value() {
        return executionService.findById(executionId).getPhases().get(0).getItems().get(0).getValue();
    }

    private ExecutionSaveDTO save(String photoValue) {
        ExecutionSaveDTO dto = new ExecutionSaveDTO();
        dto.setInspectorName("Ana");
        dto.setInspectionDate(LocalDateTime.now());
        ExecutionSaveDTO.ItemForm form = new ExecutionSaveDTO.ItemForm();
        form.setValue(photoValue);
        Map<Long, ExecutionSaveDTO.ItemForm> items = new LinkedHashMap<>();
        items.put(itemId, form);
        dto.setItems(items);
        return dto;
    }
}
