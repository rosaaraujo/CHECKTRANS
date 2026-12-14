package es.araujo.checktrans.config;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class ApiKeyTest {

    private static final String API_KEY = "clave-de-pruebas-solo-para-tests-0000";
    private static final String QUERY = "/api/verEjecucion?id=999999";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldRejectRequestsWithoutAKey() throws Exception {
        MvcResult result = mockMvc.perform(get(QUERY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Falta la clave de la API o no es v\u00e1lida"))
                .andReturn();

        assertNull(result.getRequest().getSession(false));
    }

    @Test
    void shouldRejectAWrongKeyWithoutReadingTheBody() throws Exception {
        mockMvc.perform(post("/api/templates").header(ApiKeyFilter.HEADER, API_KEY + "x")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAcceptTheRightKey() throws Exception {
        mockMvc.perform(get(QUERY).header(ApiKeyFilter.HEADER, API_KEY))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldNotAcceptABrowserUserInsteadOfTheKey() throws Exception {
        mockMvc.perform(get(QUERY).with(user("jefa").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldNotOpenTheScreensWithTheKey() throws Exception {
        mockMvc.perform(get("/users").header(ApiKeyFilter.HEADER, API_KEY))
                .andExpect(status().is3xxRedirection());
    }
}
