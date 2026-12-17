package es.araujo.checktrans.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Controller
@RequestMapping("/api-docs")
public class ApiDocsController {

    private static final String DEFINITION = "openapi.json";

    private static final String N8N_EXAMPLE = "ejemplo_n8n.json";

    private final ObjectMapper objectMapper;

    public ApiDocsController(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public String docs() {
        return "api-docs";
    }

    @GetMapping("/" + DEFINITION)
    public ResponseEntity<byte[]> definition() throws IOException {
        try (InputStream content = resource(DEFINITION).getInputStream()) {
            ObjectNode definition = (ObjectNode) objectMapper.readTree(content);
            definition.putArray("servers").addObject()
                    .put("url", ServletUriComponentsBuilder.fromCurrentContextPath().toUriString());
            return download(DEFINITION, objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(definition));
        }
    }

    @GetMapping("/" + N8N_EXAMPLE)
    public ResponseEntity<byte[]> n8nExample() throws IOException {
        return download(N8N_EXAMPLE, resource(N8N_EXAMPLE).getContentAsByteArray());
    }

    private static Resource resource(String name) {
        return new ClassPathResource("api/" + name);
    }

    private static ResponseEntity<byte[]> download(String name, byte[] content) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name).build().toString())
                .body(content);
    }
}
