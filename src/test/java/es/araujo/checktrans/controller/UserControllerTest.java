package es.araujo.checktrans.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import es.araujo.checktrans.domain.enums.UserRole;
import es.araujo.checktrans.dto.UserDTO;
import es.araujo.checktrans.exception.UserRuleException;
import es.araujo.checktrans.service.UserService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser(roles = "ADMIN")
class UserControllerTest {

    private static final UserDTO ANA = new UserDTO(1L, "ana", "Ana López", null, UserRole.ADMIN, true);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void shouldListUsers() throws Exception {
        when(userService.findAll()).thenReturn(List.of(ANA));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(view().name("user/list"))
                .andExpect(content().string(containsString("Administrador")));
    }

    @Test
    void shouldCreateUser() throws Exception {
        mockMvc.perform(post("/users")
                        .param("username", "luis")
                        .param("fullName", "Luis")
                        .param("role", "VIEWER")
                        .param("password", "secreto-123"))
                .andExpect(redirectedUrl("/users"));

        verify(userService).create(any());
    }

    @Test
    void shouldShowValidationErrorsWithoutSendingPasswordBack() throws Exception {
        mockMvc.perform(post("/users")
                        .param("username", "a b")
                        .param("fullName", "")
                        .param("role", "VIEWER")
                        .param("password", "corta"))
                .andExpect(view().name("user/form"))
                .andExpect(model().attributeHasFieldErrors("user", "username", "fullName", "password"))
                .andExpect(content().string(not(containsString("corta\""))));

        verify(userService, never()).create(any());
    }

    @Test
    void shouldShowDuplicatedUsernameNextToTheField() throws Exception {
        when(userService.create(any()))
                .thenThrow(new UserRuleException("username", "Ya existe el usuario 'ana'"));

        mockMvc.perform(post("/users")
                        .param("username", "ana")
                        .param("fullName", "Ana")
                        .param("role", "ADMIN")
                        .param("password", "secreto-123"))
                .andExpect(view().name("user/form"))
                .andExpect(model().attributeHasFieldErrors("user", "username"));
    }

    @Test
    void shouldShowEditForm() throws Exception {
        when(userService.findById(1L)).thenReturn(ANA);

        mockMvc.perform(get("/users/1/edit"))
                .andExpect(view().name("user/edit"))
                .andExpect(content().string(containsString("/users/1/password")));
    }

    @Test
    void shouldShowLastAdminError() throws Exception {
        when(userService.findById(1L)).thenReturn(ANA);
        when(userService.update(any(), any()))
                .thenThrow(new UserRuleException("active", "No se puede desactivar"));

        mockMvc.perform(post("/users/1/edit")
                        .param("fullName", "Ana")
                        .param("role", "ADMIN"))
                .andExpect(view().name("user/edit"))
                .andExpect(content().string(containsString("No se puede desactivar")));
    }

    @Test
    void shouldRejectShortNewPassword() throws Exception {
        when(userService.findById(1L)).thenReturn(ANA);

        mockMvc.perform(post("/users/1/password").param("password", "corta"))
                .andExpect(view().name("user/edit"))
                .andExpect(model().attributeHasFieldErrors("passwordChange", "password"));

        verify(userService, never()).changePassword(any(), any());
    }
}
