package es.araujo.checktrans.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.hamcrest.Matchers.containsString;

import es.araujo.checktrans.config.ApiKeyFilter;
import es.araujo.checktrans.domain.User;
import es.araujo.checktrans.domain.enums.UserRole;
import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.repository.UserRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateRepository;
import es.araujo.checktrans.service.ChecklistExecutionService;
import es.araujo.checktrans.service.ChecklistService;
import es.araujo.checktrans.service.ChecklistTemplateService;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.TestExecutionEvent;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthorshipTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChecklistTemplateRepository templateRepository;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Autowired
    private ChecklistTemplateService templateService;

    @Autowired
    private ChecklistService checklistService;

    @Autowired
    private ChecklistExecutionService executionService;

    private Long templateId;
    private Long checklistId;

    @BeforeEach
    void importByApi() throws Exception {
        User user = new User();
        user.setUsername("julia");
        user.setFullName("Julia Admin");
        user.setPasswordHash("x");
        user.setRole(UserRole.ADMIN);
        userRepository.save(user);
        send("/api/templates", Files.readString(Path.of("docs", "ejemplos", "plantilla.json")));
        send("/api/checklists", Files.readString(Path.of("docs", "ejemplos", "lista.json")));
        templateId = templateRepository.findAll().get(0).getId();
        checklistId = checklistRepository.findAll().get(0).getId();
        entityManager.flush();
    }

    @Test
    void shouldShowApiAsTheAuthorOfImportedContent() {
        ChecklistDTO checklist = checklistService.findById(checklistId);

        assertEquals("api", checklist.getCreatedByName());
        assertEquals("api", templateService.findById(templateId).getCreatedByName());
    }

    @Test
    @WithMockUser(username = "julia", roles = "ADMIN", setupBefore = TestExecutionEvent.TEST_EXECUTION)
    void shouldRecordWhoChangesAChildOfTheTemplate() {
        ChecklistTemplateCreateDTO content = templateService.findContent(templateId);
        content.getPhases().get(0).getItems().get(0).setDescription("Otra descripcion");

        templateService.update(templateId, content);
        entityManager.flush();

        ChecklistTemplateDTO template = templateService.findById(templateId);
        assertEquals("api", template.getCreatedByName());
        assertEquals("Julia Admin", template.getUpdatedByName());
        assertEquals("Julia Admin", templateService.findVersionsByTemplateId(templateId).get(0).getCreatedByName());
    }

    @Test
    @WithMockUser(username = "julia", roles = "ADMIN", setupBefore = TestExecutionEvent.TEST_EXECUTION)
    void shouldRecordWhoStartsAnExecution() {
        ChecklistExecutionDTO execution = executionService.startExecution(checklistId);
        entityManager.flush();

        assertEquals("Julia Admin", execution.getCreatedByName());
        assertNull(execution.getPhases().get(0).getCompletedByName());
    }

    @Test
    void shouldRecordWhoCompletesAnInspection() throws Exception {
        send("/api/crearEjecucion", "{\"checklistId\":" + checklistId + ",\"inspector\":\"Ana\",\"headers\":"
                + "{\"MAT\":\"1234ABC\",\"KM\":\"1500\",\"FEC\":\"2026-12-14\",\"TUR\":\"Tarde\"}}");
        entityManager.flush();
        entityManager.clear();

        ChecklistExecutionDTO execution = executionService.startExecution(checklistId);

        assertEquals("Ana", execution.getPhases().get(0).getInspectorName());
        assertEquals("api", execution.getPhases().get(0).getCompletedByName());
    }

    @Test
    void shouldShowADashForContentWithoutAuthor() throws Exception {
        entityManager.createNativeQuery("update checklists set created_by = null, updated_by = null").executeUpdate();
        entityManager.clear();

        mockMvc.perform(get("/checklists/" + checklistId).with(user("julia").roles("ADMIN")).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("por -")));
    }

    private void send(String url, String json) throws Exception {
        mockMvc.perform(post(url).header(ApiKeyFilter.HEADER, API_KEY).contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8).content(json))
                .andExpect(status().isCreated());
    }
}
