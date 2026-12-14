package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.User;
import es.araujo.checktrans.domain.enums.UserRole;
import es.araujo.checktrans.dto.UserCreateDTO;
import es.araujo.checktrans.dto.UserDTO;
import es.araujo.checktrans.dto.UserEditDTO;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.exception.UserRuleException;
import es.araujo.checktrans.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {

    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final ApplicationEventPublisher events;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<UserDTO> findAll() {
        return userRepository.findAllByOrderByUsernameAsc().stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public UserDTO findById(Long id) {
        return toDTO(getUser(id));
    }

    @Transactional(readOnly = true)
    public String findFullName(String username) {
        return userRepository.findByUsername(username).map(User::getFullName).orElse(null);
    }

    @Transactional(readOnly = true)
    public boolean hasActiveAdmin() {
        return userRepository.existsByRoleAndActiveTrue(UserRole.ADMIN);
    }

    public UserDTO create(UserCreateDTO dto) {
        String username = dto.getUsername().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsername(username)) {
            throw duplicated(username);
        }
        User user = new User();
        user.setUsername(username);
        user.setFullName(dto.getFullName().trim());
        user.setEmail(clean(dto.getEmail()));
        user.setRole(dto.getRole());
        user.setPasswordHash(encode(dto.getPassword()));
        try {
            return toDTO(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            throw duplicated(username);
        }
    }

    public UserDTO update(Long id, UserEditDTO dto) {
        List<User> activeAdmins = userRepository.findByRoleAndActiveTrue(UserRole.ADMIN);
        User user = getUser(id);
        boolean lastAdmin = activeAdmins.size() == 1 && activeAdmins.get(0).getId().equals(user.getId());
        if (lastAdmin && dto.getRole() != UserRole.ADMIN) {
            throw new UserRuleException("role", "Es el \u00fanico administrador activo: no se puede cambiar su rol");
        }
        if (lastAdmin && !dto.isActive()) {
            throw new UserRuleException("active", "Es el \u00fanico administrador activo: no se puede desactivar");
        }
        boolean accessChanged = user.getRole() != dto.getRole() || user.isActive() != dto.isActive();
        user.setFullName(dto.getFullName().trim());
        user.setEmail(clean(dto.getEmail()));
        user.setRole(dto.getRole());
        user.setActive(dto.isActive());
        if (accessChanged) {
            events.publishEvent(new UserAccessChangedEvent(user.getUsername()));
        }
        return toDTO(user);
    }

    public void changePassword(Long id, String password) {
        User user = getUser(id);
        user.setPasswordHash(encode(password));
        events.publishEvent(new UserAccessChangedEvent(user.getUsername()));
    }

    private String encode(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new UserRuleException("password",
                    "La contrase\u00f1a es demasiado larga: los acentos y s\u00edmbolos ocupan m\u00e1s");
        }
        return passwordEncoder.encode(password);
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private UserRuleException duplicated(String username) {
        return new UserRuleException("username", "Ya existe el usuario '" + username + "'");
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UserDTO toDTO(User user) {
        return new UserDTO(user.getId(), user.getUsername(), user.getFullName(), user.getEmail(),
                user.getRole(), user.isActive());
    }
}
