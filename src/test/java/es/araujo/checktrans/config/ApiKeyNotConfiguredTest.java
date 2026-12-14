package es.araujo.checktrans.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "checktrans.api.key=corta")
@AutoConfigureMockMvc
class ApiKeyNotConfiguredTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldKeepTheApiClosedWhenTheKeyIsTooShort() throws Exception {
        mockMvc.perform(get("/api/verEjecucion?id=1").header(ApiKeyFilter.HEADER, "corta"))
                .andExpect(status().isUnauthorized());
    }
}
