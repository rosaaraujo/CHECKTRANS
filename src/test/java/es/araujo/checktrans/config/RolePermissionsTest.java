package es.araujo.checktrans.config;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RolePermissionsTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";

    private static final List<String> SHARED_PAGES = List.of("/templates", "/checklists", "/executions");

    private static final List<String> ADMIN_PAGES = List.of("/users", "/users/new", "/demo-ui",
            "/templates/new", "/templates/999999/edit", "/checklists/new", "/checklists/from-template/999999",
            "/builder", "/builder/template/999999", "/builder/list/999999",
            "/checklists/999999/edit", "/checklists/999999/pdf-layout");

    private static final List<String> FILL_ACTIONS = List.of("/executions/start/999999",
            "/executions/999999/inspections/1/save", "/executions/999999/inspections/1/complete",
            "/executions/999999/reopen");

    private static final List<String> ADMIN_ACTIONS = List.of("/users", "/users/999999/edit",
            "/users/999999/password", "/templates", "/templates/999999/edit", "/templates/999999/deactivate",
            "/checklists", "/checklists/999999/edit", "/checklists/999999/delete",
            "/checklists/999999/pdf-layout",
            "/executions/999999/status", "/una/pantalla/futura");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChecklistRepository checklistRepository;

    @Autowired
    private ChecklistExecutionRepository executionRepository;

    @Test
    void shouldLetEveryRoleSeeSharedPages() throws Exception {
        for (String role : List.of("ADMIN", "INSPECTOR", "VIEWER")) {
            for (String page : SHARED_PAGES) {
                assertEquals(200, read(page, role), role + " " + page);
            }
        }
    }

    @Test
    void shouldShowTheIndicatorsOnlyToAdminsAndViewers() throws Exception {
        assertEquals(200, read("/dashboard", "ADMIN"));
        assertEquals(200, read("/dashboard", "VIEWER"));
        assertEquals(403, read("/dashboard", "INSPECTOR"));
        mockMvc.perform(get("/executions").with(as("INSPECTOR")))
                .andExpect(content().string(not(containsString("href=\"/dashboard\""))));
    }

    @Test
    void shouldReserveAdminPagesForAdmins() throws Exception {
        for (String page : ADMIN_PAGES) {
            assertNotEquals(403, read(page, "ADMIN"), page);
            assertEquals(403, read(page, "INSPECTOR"), page);
            assertEquals(403, read(page, "VIEWER"), page);
        }
    }

    @Test
    void shouldLetAdminsAndInspectorsFillExecutions() throws Exception {
        for (String action : FILL_ACTIONS) {
            assertNotEquals(403, send(action, "ADMIN"), action);
            assertNotEquals(403, send(action, "INSPECTOR"), action);
            assertEquals(403, send(action, "VIEWER"), action);
        }
    }

    @Test
    void shouldReserveEveryOtherActionForAdmins() throws Exception {
        for (String action : ADMIN_ACTIONS) {
            assertNotEquals(403, send(action, "ADMIN"), action);
            assertEquals(403, send(action, "INSPECTOR"), action);
            assertEquals(403, send(action, "VIEWER"), action);
        }
    }

    @Test
    void shouldShowTheForbiddenPageWithoutTheServerErrorBanner() throws Exception {
        mockMvc.perform(get("/error").accept(MediaType.TEXT_HTML).with(as("VIEWER"))
                        .requestAttr("jakarta.servlet.error.status_code", 403))
                .andExpect(content().string(containsString("No tiene permiso")))
                .andExpect(content().string(not(containsString("alert-danger"))));
    }

    @Test
    void shouldShowOnlyTheAllowedButtons() throws Exception {
        mockMvc.perform(get("/templates").with(as("ADMIN")))
                .andExpect(content().string(containsString("href=\"/templates/new\"")))
                .andExpect(content().string(containsString("href=\"/users\"")));

        for (String role : List.of("INSPECTOR", "VIEWER")) {
            mockMvc.perform(get("/templates").with(as(role)))
                    .andExpect(content().string(not(containsString("href=\"/templates/new\""))))
                    .andExpect(content().string(not(containsString("href=\"/users\""))))
                    .andExpect(content().string(not(containsString("href=\"/checklists/new\""))));
        }
    }

    @Test
    void shouldShowTheExecutionReadOnlyToViewers() throws Exception {
        String detail = createExecution();

        mockMvc.perform(get(detail).with(as("INSPECTOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<fieldset disabled"))))
                .andExpect(content().string(containsString("Completar inspecci")))
                .andExpect(content().string(containsString("Reabrir")));
        mockMvc.perform(get(detail).with(as("VIEWER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<fieldset disabled")))
                .andExpect(content().string(not(containsString("Completar inspecci"))))
                .andExpect(content().string(not(containsString("Reabrir"))));
    }

    private String createExecution() throws Exception {
        sendJson("/api/checklists", Files.readString(Path.of("docs", "ejemplos", "lista.json")));
        Long checklistId = checklistRepository.findAll().get(0).getId();
        sendJson("/api/crearEjecucion", """
                {"checklistId":%d,"inspector":"Ana",
                 "headers":{"MAT":"1234ABC","KM":"1500","FEC":"2026-12-14","TUR":"Tarde"}}"""
                .formatted(checklistId));
        return "/executions/" + executionRepository.findAll().get(0).getId();
    }

    private void sendJson(String path, String json) throws Exception {
        mockMvc.perform(post(path).header(ApiKeyFilter.HEADER, API_KEY).contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8).content(json))
                .andExpect(status().isCreated());
    }

    private int read(String path, String role) throws Exception {
        return mockMvc.perform(get(path).with(as(role))).andReturn().getResponse().getStatus();
    }

    private int send(String path, String role) throws Exception {
        return mockMvc.perform(post(path).header(ApiKeyFilter.HEADER, API_KEY).with(as(role)).with(csrf())).andReturn().getResponse().getStatus();
    }

    private RequestPostProcessor as(String role) {
        return user("prueba").roles(role);
    }
}
