package es.araujo.checktrans.config;

import es.araujo.checktrans.domain.enums.UserRole;
import es.araujo.checktrans.dto.UserCreateDTO;
import es.araujo.checktrans.exception.UserRuleException;
import es.araujo.checktrans.service.UserService;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class FirstAdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstAdminInitializer.class);

    private final UserService userService;
    private final ChecktransProperties properties;
    private final Validator validator;

    public FirstAdminInitializer(UserService userService, ChecktransProperties properties, Validator validator) {
        this.userService = userService;
        this.properties = properties;
        this.validator = validator;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userService.hasActiveAdmin()) {
            return;
        }
        ChecktransProperties.Admin admin = properties.getAdmin();
        if (isBlank(admin.getUsername()) || isBlank(admin.getPassword())) {
            log.warn("No hay ning\u00fan administrador activo. Defina CHECKTRANS_ADMIN_USERNAME y CHECKTRANS_ADMIN_PASSWORD "
                    + "para crear uno.");
            return;
        }
        UserCreateDTO dto = new UserCreateDTO();
        dto.setUsername(admin.getUsername());
        dto.setFullName("Administrador");
        dto.setRole(UserRole.ADMIN);
        dto.setPassword(admin.getPassword());
        if (!validator.validate(dto).isEmpty()) {
            warnInvalid();
            return;
        }
        try {
            userService.create(dto);
            log.info("Creado el primer administrador");
        } catch (UserRuleException e) {
            log.warn("No se ha creado el administrador: {}", e.getMessage());
        }
    }

    private void warnInvalid() {
        log.warn("No se ha creado el primer administrador: el usuario debe tener de 3 a 50 caracteres "
                + "(letras, n\u00fameros, punto, guion) y la contrase\u00f1a de 8 a 72.");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
