package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.araujo.checktrans.config.ChecktransProperties;
import es.araujo.checktrans.config.FirstAdminInitializer;
import es.araujo.checktrans.config.PasswordConfig;
import es.araujo.checktrans.domain.enums.UserRole;
import es.araujo.checktrans.dto.UserCreateDTO;
import es.araujo.checktrans.dto.UserDTO;
import es.araujo.checktrans.dto.UserEditDTO;
import es.araujo.checktrans.exception.UserRuleException;
import es.araujo.checktrans.repository.UserRepository;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;

@DataJpaTest
@Import({UserService.class, PasswordConfig.class})
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldCreateUserWithLowercaseNameAndEncryptedPassword() {
        UserCreateDTO dto = newUser("  Ana.Lopez ", UserRole.INSPECTOR);

        UserDTO created = userService.create(dto);

        assertEquals("ana.lopez", created.username());
        assertNull(created.email());
        assertTrue(created.active());
        String hash = userRepository.findById(created.id()).orElseThrow().getPasswordHash();
        assertNotEquals("secreto-123", hash);
        assertTrue(passwordEncoder.matches("secreto-123", hash));
    }

    @Test
    void shouldRejectDuplicatedUsername() {
        userService.create(newUser("ana", UserRole.ADMIN));
        UserCreateDTO duplicated = newUser("ANA", UserRole.VIEWER);

        UserRuleException error = assertThrows(UserRuleException.class, () -> userService.create(duplicated));

        assertEquals("username", error.getField());
    }

    @Test
    void shouldRejectPasswordLongerThanBcryptAllows() {
        UserCreateDTO dto = newUser("ana", UserRole.ADMIN);
        dto.setPassword("ñ".repeat(40));

        UserRuleException error = assertThrows(UserRuleException.class, () -> userService.create(dto));

        assertEquals("password", error.getField());
    }

    @Test
    void shouldNotDeactivateOrDemoteLastActiveAdmin() {
        UserDTO admin = userService.create(newUser("ana", UserRole.ADMIN));
        UserEditDTO inactive = edit(UserRole.ADMIN, false);
        UserEditDTO demoted = edit(UserRole.VIEWER, true);

        UserRuleException deactivate = assertThrows(UserRuleException.class,
                () -> userService.update(admin.id(), inactive));
        UserRuleException demote = assertThrows(UserRuleException.class,
                () -> userService.update(admin.id(), demoted));

        assertEquals("active", deactivate.getField());
        assertEquals("role", demote.getField());
    }

    @Test
    void shouldDeactivateAdminWhenAnotherRemains() {
        UserDTO first = userService.create(newUser("ana", UserRole.ADMIN));
        userService.create(newUser("luis", UserRole.ADMIN));

        UserDTO updated = userService.update(first.id(), edit(UserRole.ADMIN, false));

        assertEquals(false, updated.active());
    }

    @Test
    void shouldChangePassword() {
        UserDTO user = userService.create(newUser("ana", UserRole.ADMIN));

        userService.changePassword(user.id(), "otra-clave-456");

        String hash = userRepository.findById(user.id()).orElseThrow().getPasswordHash();
        assertTrue(passwordEncoder.matches("otra-clave-456", hash));
    }

    @Test
    void shouldCreateFirstAdminOnlyWhenThereIsNoActiveAdmin() {
        initializer("Jefa", "secreto-123").run(new DefaultApplicationArguments());

        initializer("otro", "secreto-123").run(new DefaultApplicationArguments());

        assertEquals(1, userRepository.count());
        assertEquals("jefa", userService.findAll().get(0).username());
        assertEquals(UserRole.ADMIN, userService.findAll().get(0).role());
    }

    @Test
    void shouldCreateAdminNextToOtherUsersWithoutChangingThem() {
        userService.create(newUser("insp", UserRole.INSPECTOR));

        initializer("jefa", "secreto-123").run(new DefaultApplicationArguments());

        assertEquals(2, userRepository.count());
        assertEquals(UserRole.INSPECTOR, userRepository.findByUsername("insp").orElseThrow().getRole());
        assertEquals(UserRole.ADMIN, userRepository.findByUsername("jefa").orElseThrow().getRole());
    }

    @Test
    void shouldNotTurnAnExistingUserIntoAdmin() {
        userService.create(newUser("insp", UserRole.INSPECTOR));

        initializer("insp", "secreto-123").run(new DefaultApplicationArguments());

        assertEquals(1, userRepository.count());
        assertEquals(UserRole.INSPECTOR, userRepository.findByUsername("insp").orElseThrow().getRole());
    }

    @Test
    void shouldNotCreateFirstAdminWithoutValidCredentials() {
        initializer(null, null).run(new DefaultApplicationArguments());
        initializer("jefa", "corta").run(new DefaultApplicationArguments());

        assertEquals(0, userRepository.count());
    }

    private FirstAdminInitializer initializer(String username, String password) {
        ChecktransProperties properties = new ChecktransProperties();
        properties.getAdmin().setUsername(username);
        properties.getAdmin().setPassword(password);
        return new FirstAdminInitializer(userService, properties,
                Validation.buildDefaultValidatorFactory().getValidator());
    }

    private UserCreateDTO newUser(String username, UserRole role) {
        UserCreateDTO dto = new UserCreateDTO();
        dto.setUsername(username);
        dto.setFullName("Nombre de prueba");
        dto.setEmail(" ");
        dto.setRole(role);
        dto.setPassword("secreto-123");
        return dto;
    }

    private UserEditDTO edit(UserRole role, boolean active) {
        UserEditDTO dto = new UserEditDTO();
        dto.setFullName("Nombre de prueba");
        dto.setRole(role);
        dto.setActive(active);
        return dto;
    }
}
