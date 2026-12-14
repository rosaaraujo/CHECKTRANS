package es.araujo.checktrans.config;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.araujo.checktrans.domain.enums.UserRole;
import es.araujo.checktrans.dto.UserCreateDTO;
import es.araujo.checktrans.dto.UserDTO;
import es.araujo.checktrans.dto.UserEditDTO;
import es.araujo.checktrans.repository.UserRepository;
import es.araujo.checktrans.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityTest {

    private static final String PASSWORD = "secreto-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    void shouldSendAnonymousVisitorsToLogin() throws Exception {
        mockMvc.perform(get("/users"))
                .andExpect(redirectedUrlPattern("**/login"));
        mockMvc.perform(get("/templates"))
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void shouldKeepLoginResourcesHealthAndApiOpen() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/css/app.css")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/api/verEjecucion").param("id", "999999")).andExpect(status().isNotFound());
    }

    @Test
    void shouldLogInIgnoringCaseAndShowTheUserInTheMenu() throws Exception {
        create("ana");

        MockHttpSession session = session("ANA");

        mockMvc.perform(get("/users").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(">ana</span>")))
                .andExpect(content().string(containsString("action=\"/logout\"")));
    }

    @Test
    void shouldReturnToTheRequestedPageAfterLogin() throws Exception {
        create("ana");
        MockHttpSession session = (MockHttpSession) mockMvc.perform(get("/templates/new"))
                .andReturn().getRequest().getSession();

        mockMvc.perform(post("/login").session(session).with(csrf())
                        .param("username", "ana")
                        .param("password", PASSWORD))
                .andExpect(redirectedUrlPattern("**/templates/new?continue"));
    }

    @Test
    void shouldRejectWrongPasswordAndInactiveUser() throws Exception {
        create("ana");
        UserDTO luis = create("luis");
        deactivate(luis);

        mockMvc.perform(formLogin().user("ana").password("otra-clave"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
        mockMvc.perform(formLogin().user("luis").password(PASSWORD))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void shouldLockTheUserAfterFiveFailures() throws Exception {
        create("bloqueado");
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(formLogin().user("bloqueado").password("otra-clave"));
        }

        mockMvc.perform(formLogin().user("bloqueado").password(PASSWORD))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void shouldLogOut() throws Exception {
        create("ana");
        MockHttpSession session = session("ana");

        mockMvc.perform(post("/logout").session(session).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"));

        mockMvc.perform(get("/users").session(session))
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void shouldCloseSessionsWhenUserIsDeactivated() throws Exception {
        create("jefa");
        UserDTO luis = create("luis");
        MockHttpSession session = session("luis");

        deactivate(luis);

        mockMvc.perform(get("/users").session(session))
                .andExpect(redirectedUrl("/login?expired"));
    }

    @Test
    void shouldCloseSessionsWhenPasswordChanges() throws Exception {
        UserDTO ana = create("ana");
        MockHttpSession session = session("ana");

        userService.changePassword(ana.id(), "otra-clave-456");

        mockMvc.perform(get("/users").session(session))
                .andExpect(redirectedUrl("/login?expired"));
    }

    @Test
    void shouldSendFormsWithoutSessionBackToLogin() throws Exception {
        mockMvc.perform(post("/users").param("username", "intruso"))
                .andExpect(redirectedUrl("/login?expired"));
    }

    private MockHttpSession session(String username) throws Exception {
        return (MockHttpSession) mockMvc.perform(formLogin().user(username).password(PASSWORD))
                .andExpect(authenticated())
                .andReturn().getRequest().getSession(false);
    }

    private UserDTO create(String username) {
        UserCreateDTO dto = new UserCreateDTO();
        dto.setUsername(username);
        dto.setFullName("Nombre de prueba");
        dto.setRole(UserRole.ADMIN);
        dto.setPassword(PASSWORD);
        return userService.create(dto);
    }

    private void deactivate(UserDTO user) {
        UserEditDTO dto = new UserEditDTO();
        dto.setFullName(user.fullName());
        dto.setRole(user.role());
        dto.setActive(false);
        userService.update(user.id(), dto);
    }
}
