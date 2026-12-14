package es.araujo.checktrans.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:production-profile;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=solo-pruebas"})
@ActiveProfiles({"test", "prod"})
class ProductionProfileTest {

    @LocalServerPort
    private int port;

    @Test
    void shouldMarkTheSessionCookieAsSecure() throws Exception {
        HttpResponse<String> response = get("/login");

        assertTrue(response.headers().allValues("set-cookie").stream()
                .anyMatch(cookie -> cookie.startsWith("JSESSIONID=") && cookie.contains("Secure")));
    }

    @Test
    void shouldRedirectWithHttpsBehindTheProxy() throws Exception {
        HttpResponse<String> response = get("/checklists", "X-Forwarded-Proto", "https");

        assertEquals(302, response.statusCode());
        assertTrue(response.headers().firstValue("location").orElseThrow().startsWith("https://"));
    }

    @Test
    void shouldNameTheMissingSettings() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("spring.datasource.url", "jdbc:postgresql://db:5432/checktrans")
                .withProperty("spring.datasource.username", "checktrans")
                .withProperty("spring.datasource.password", "");

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> ProductionConfig.check(environment));

        assertEquals("Faltan variables de entorno: SPRING_DATASOURCE_PASSWORD", error.getMessage());
    }

    private HttpResponse<String> get(String path, String... headers) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Accept", "text/html");
        if (headers.length > 0) {
            request.headers(headers);
        }
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
