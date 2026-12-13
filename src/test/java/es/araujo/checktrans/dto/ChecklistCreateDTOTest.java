package es.araujo.checktrans.dto;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChecklistCreateDTOTest {

    @Test
    void shouldSetAndGetFields() {
        ChecklistCreateDTO dto = new ChecklistCreateDTO();

        dto.setCode("CT-001");
        dto.setName("Lista");

        assertEquals("CT-001", dto.getCode());
        assertEquals("Lista", dto.getName());
    }

    @Test
    void shouldResolveAllValidationMessages_whenFieldsAreInvalid() {
        ChecklistCreateDTO missing = new ChecklistCreateDTO();
        ChecklistCreateDTO tooLong = new ChecklistCreateDTO();
        tooLong.setCode("x".repeat(21));
        tooLong.setName("x".repeat(201));
        List<String> messages = new ArrayList<>();
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            for (Object dto : List.of(missing, tooLong)) {
                validator.validate(dto).stream()
                        .map(ConstraintViolation::getMessage)
                        .forEach(messages::add);
            }
        }

        assertEquals(3, messages.size());
        assertEquals(List.of(), messages.stream().filter(m -> m.startsWith("{")).toList());
    }
}
