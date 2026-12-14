package es.araujo.checktrans.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@WebMvcTest(TestController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturn404ForResourceNotFound() throws Exception {
        mockMvc.perform(get("/test/resource/999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(model().attributeExists("error"));
    }

    @Test
    void shouldReturn409ForDuplicateCode() throws Exception {
        mockMvc.perform(get("/test/duplicate/CT-001"))
                .andExpect(status().isConflict())
                .andExpect(view().name("error/409"))
                .andExpect(model().attributeExists("error"));
    }

    @Test
    void shouldReturn404_whenUrlDoesNotExist() throws Exception {
        mockMvc.perform(get("/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(model().attribute("error", "La p\u00e1gina solicitada no existe"));
    }

    @Test
    void shouldReturn405_whenMethodIsNotAllowed() throws Exception {
        mockMvc.perform(get("/test/only-post"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "POST"))
                .andExpect(view().name("error/405"));
    }

    @Test
    void shouldReturn404_whenPathValueHasTheWrongType() throws Exception {
        mockMvc.perform(get("/test/resource/abc"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    void shouldReturn400_whenParameterHasTheWrongType() throws Exception {
        mockMvc.perform(get("/test/page").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"));
    }

    @Test
    void shouldReturn500ForGeneralError() throws Exception {
        mockMvc.perform(get("/test/error"))
                .andExpect(status().isInternalServerError())
                .andExpect(view().name("error/500"))
                .andExpect(model().attributeExists("error"))
                .andExpect(model().attributeExists("details"));
    }
}

@Controller
class TestController {

    @GetMapping("/test/resource/{id}")
    public String throwNotFound(@PathVariable Long id) {
        throw new ResourceNotFoundException("Entity", id);
    }

    @GetMapping("/test/duplicate/{code}")
    public String throwDuplicate(@PathVariable String code) {
        throw new DuplicateCodeException(code);
    }

    @PostMapping("/test/only-post")
    public String onlyPost() {
        return "error/404";
    }

    @GetMapping("/test/page")
    public String page(@RequestParam int page) {
        return "error/404";
    }

    @GetMapping("/test/error")
    public String throwGeneral() {
        throw new RuntimeException("Unexpected failure");
    }
}
