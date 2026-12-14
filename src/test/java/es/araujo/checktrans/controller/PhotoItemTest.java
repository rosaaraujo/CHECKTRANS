package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ExecutionSaveDTO;
import es.araujo.checktrans.exception.ExecutionClosedException;
import es.araujo.checktrans.exception.InspectionRejectedException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.service.ChecklistExecutionService;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PhotoItemTest {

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
                {"code":"FOTO","name":"Con foto","phases":[{"code":"F","name":"Cabina","items":[
                  {"code":"A","description":"Golpe","itemType":"PHOTO","required":true,"options":"x-y"},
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
    void shouldAttachReplaceAndRemoveThePhoto() throws Exception {
        byte[] second = jpeg(20);
        Long firstId = executionService.attachPhoto(executionId, inspectionId, itemId, jpeg(10));

        Long secondId = executionService.attachPhoto(executionId, inspectionId, itemId, second);

        assertNotEquals(firstId, secondId);
        assertArrayEquals(second, executionService.findPhoto(secondId));
        assertThrows(ResourceNotFoundException.class, () -> executionService.findPhoto(firstId));
        executionService.removePhoto(executionId, inspectionId, itemId);
        assertNull(value());
        assertThrows(ResourceNotFoundException.class, () -> executionService.findPhoto(secondId));
    }

    @Test
    void shouldKeepThePhotoWhenTheInspectionIsSaved() throws Exception {
        Long photoId = executionService.attachPhoto(executionId, inspectionId, itemId, jpeg(10));

        executionService.saveInspection(executionId, inspectionId, save("otro"));

        assertEquals(photoId.toString(), value());
    }

    @Test
    void shouldRequireThePhotoToCompleteAndThenCloseIt() throws Exception {
        executionService.saveInspection(executionId, inspectionId, save(null));
        assertThrows(InspectionRejectedException.class,
                () -> executionService.completeInspection(executionId, inspectionId));
        executionService.attachPhoto(executionId, inspectionId, itemId, jpeg(10));

        executionService.completeInspection(executionId, inspectionId);

        assertThrows(ExecutionClosedException.class,
                () -> executionService.removePhoto(executionId, inspectionId, itemId));
    }

    @Test
    void shouldRejectWhatIsNotAJpegOrAPhotoItem() throws Exception {
        byte[] png = image(10, "png");

        assertThrows(InspectionRejectedException.class,
                () -> executionService.attachPhoto(executionId, inspectionId, itemId, png));
        assertThrows(InspectionRejectedException.class,
                () -> executionService.attachPhoto(executionId, inspectionId, itemId, "hola".getBytes()));
        assertThrows(InspectionRejectedException.class,
                () -> executionService.attachPhoto(executionId, inspectionId, textItemId, jpeg(10)));
    }

    @Test
    void shouldUploadFromTheScreenOnlyAsInspectorOrAdmin() throws Exception {
        String url = "/executions/" + executionId + "/inspections/" + inspectionId + "/items/" + itemId + "/photo";
        MockMultipartFile file = new MockMultipartFile("file", "foto.jpg", "image/jpeg", jpeg(10));

        mockMvc.perform(multipart(url).file(file).with(csrf()).with(user("v").roles("VIEWER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(multipart(url).file(file).with(csrf()).with(user("i").roles("INSPECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(containsString("/executions/photos/")));

        mockMvc.perform(get("/executions/photos/" + value()).with(user("v").roles("VIEWER")))
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));
        mockMvc.perform(get("/executions/" + executionId).with(user("v").roles("VIEWER")))
                .andExpect(content().string(containsString("/executions/photos/" + value())));
        mockMvc.perform(post(url + "/delete").with(csrf()).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk());
        assertNull(value());
    }

    @Test
    void shouldGiveThePhotoThroughTheApiOnlyWithTheKey() throws Exception {
        Long photoId = executionService.attachPhoto(executionId, inspectionId, itemId, jpeg(10));

        mockMvc.perform(get("/api/verEjecucion").param("id", executionId.toString())
                        .header(ApiKeyFilter.HEADER, API_KEY))
                .andExpect(jsonPath("$.inspections[0].items[0].value").value("/api/verFoto?id=" + photoId));
        mockMvc.perform(get("/api/verFoto").param("id", photoId.toString()).header(ApiKeyFilter.HEADER, API_KEY))
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));
        mockMvc.perform(get("/api/verFoto").param("id", photoId.toString()))
                .andExpect(status().isUnauthorized());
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

    private static byte[] jpeg(int side) throws IOException {
        return image(side, "jpg");
    }

    private static byte[] image(int side, String format) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(side, side, BufferedImage.TYPE_INT_RGB), format, output);
        return output.toByteArray();
    }
}
