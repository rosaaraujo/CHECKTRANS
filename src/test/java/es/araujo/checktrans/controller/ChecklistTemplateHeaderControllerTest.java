package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderDTO;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.service.ChecklistTemplateHeaderService;
import es.araujo.checktrans.service.ChecklistTemplateService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ChecklistTemplateHeaderController.class)
class ChecklistTemplateHeaderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChecklistTemplateHeaderService headerService;

    @MockitoBean
    private ChecklistTemplateService templateService;

    @Test
    void shouldShowListPage() throws Exception {
        ChecklistTemplateDTO templateDto = new ChecklistTemplateDTO();
        templateDto.setId(1L);
        templateDto.setCode("TMP-001");

        when(templateService.findById(1L)).thenReturn(templateDto);
        when(headerService.findByTemplateId(1L)).thenReturn(List.of());

        mockMvc.perform(get("/templates/1/headers"))
                .andExpect(status().isOk())
                .andExpect(view().name("header/list"))
                .andExpect(model().attributeExists("template"))
                .andExpect(model().attributeExists("headers"));
    }

    @Test
    void shouldShowCreateForm() throws Exception {
        ChecklistTemplateDTO templateDto = new ChecklistTemplateDTO();
        templateDto.setId(1L);

        when(templateService.findById(1L)).thenReturn(templateDto);

        mockMvc.perform(get("/templates/1/headers/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("header/form"))
                .andExpect(model().attributeExists("template"))
                .andExpect(model().attributeExists("header"))
                .andExpect(model().attributeExists("headerTypes"))
                .andExpect(content().string(containsString("toggleOptions")));
    }

    @Test
    void shouldCreateHeader() throws Exception {
        ChecklistTemplateDTO templateDto = new ChecklistTemplateDTO();
        templateDto.setId(1L);

        when(templateService.findById(1L)).thenReturn(templateDto);

        mockMvc.perform(post("/templates/1/headers")
                        .param("code", "HDR-001")
                        .param("label", "Matricula")
                        .param("headerType", "TEXT")
                        .param("headerOrder", "1")
                        .param("required", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/templates/1/headers"));
    }

    @Test
    void shouldReturnFormOnValidationErrors() throws Exception {
        ChecklistTemplateDTO templateDto = new ChecklistTemplateDTO();
        templateDto.setId(1L);

        when(templateService.findById(1L)).thenReturn(templateDto);

        mockMvc.perform(post("/templates/1/headers")
                        .param("code", "")
                        .param("label", "")
                        .param("headerType", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("header/form"));
    }

    @Test
    void shouldReturnFormOnDuplicateCodeOnCreate() throws Exception {
        ChecklistTemplateDTO templateDto = new ChecklistTemplateDTO();
        templateDto.setId(1L);

        when(templateService.findById(1L)).thenReturn(templateDto);
        when(headerService.create(any(Long.class), any(ChecklistTemplateHeaderCreateDTO.class)))
                .thenThrow(new DuplicateCodeException("Header", "HDR-001"));

        mockMvc.perform(post("/templates/1/headers")
                        .param("code", "HDR-001")
                        .param("label", "Matricula")
                        .param("headerType", "TEXT")
                        .param("headerOrder", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("header/form"))
                .andExpect(model().attributeExists("template"))
                .andExpect(model().attributeExists("headerTypes"))
                .andExpect(content().string(containsString("is-invalid")));
    }

    @Test
    void shouldShowEditForm() throws Exception {
        ChecklistTemplateDTO templateDto = new ChecklistTemplateDTO();
        templateDto.setId(1L);

        ChecklistTemplateHeaderDTO headerDto = new ChecklistTemplateHeaderDTO();
        headerDto.setId(10L);
        headerDto.setCode("HDR-001");
        headerDto.setLabel("Matricula");
        headerDto.setHeaderOrder(1);
        headerDto.setHeaderType("TEXT");
        headerDto.setRequired(true);

        when(templateService.findById(1L)).thenReturn(templateDto);
        when(headerService.findById(1L, 10L)).thenReturn(headerDto);

        mockMvc.perform(get("/templates/1/headers/10/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("header/form"))
                .andExpect(model().attributeExists("template"))
                .andExpect(model().attributeExists("header"))
                .andExpect(model().attributeExists("headerId"))
                .andExpect(model().attributeExists("headerTypes"));
    }

    @Test
    void shouldUpdateHeader() throws Exception {
        mockMvc.perform(post("/templates/1/headers/10/edit")
                        .param("code", "HDR-002")
                        .param("label", "Actualizado")
                        .param("headerType", "TEXT")
                        .param("headerOrder", "2")
                        .param("required", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/templates/1/headers"));
    }

    @Test
    void shouldReturnEditFormOnValidationErrors() throws Exception {
        ChecklistTemplateDTO templateDto = new ChecklistTemplateDTO();
        templateDto.setId(1L);

        when(templateService.findById(1L)).thenReturn(templateDto);

        mockMvc.perform(post("/templates/1/headers/10/edit")
                        .param("code", "")
                        .param("label", "")
                        .param("headerType", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("header/form"))
                .andExpect(model().attributeExists("headerId"))
                .andExpect(model().attributeExists("headerTypes"));
    }

    @Test
    void shouldReturnFormOnDuplicateCodeOnUpdate() throws Exception {
        ChecklistTemplateDTO templateDto = new ChecklistTemplateDTO();
        templateDto.setId(1L);

        when(templateService.findById(1L)).thenReturn(templateDto);
        when(headerService.update(any(Long.class), any(Long.class), any(ChecklistTemplateHeaderCreateDTO.class)))
                .thenThrow(new DuplicateCodeException("Header", "HDR-002"));

        mockMvc.perform(post("/templates/1/headers/10/edit")
                        .param("code", "HDR-002")
                        .param("label", "Actualizado")
                        .param("headerType", "TEXT")
                        .param("headerOrder", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("header/form"))
                .andExpect(model().attributeExists("headerId"))
                .andExpect(model().attributeExists("headerTypes"));
    }

    @Test
    void shouldDeleteHeader() throws Exception {
        doNothing().when(headerService).delete(1L, 10L);

        mockMvc.perform(post("/templates/1/headers/10/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/templates/1/headers"));
    }
}
