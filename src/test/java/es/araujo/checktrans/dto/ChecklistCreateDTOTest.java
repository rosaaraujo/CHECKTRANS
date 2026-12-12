package es.araujo.checktrans.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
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
        LocalDateTime now = LocalDateTime.now();
        ChecklistCreateDTO dto = new ChecklistCreateDTO();
        dto.setCode("CT-001");
        dto.setInspectorName("Inspector");
        dto.setCheckDate(now);
        dto.setObservations("Some notes");

        assertEquals("CT-001", dto.getCode());
        assertEquals("Inspector", dto.getInspectorName());
        assertEquals(now, dto.getCheckDate());
        assertEquals("Some notes", dto.getObservations());
    }

    @Test
    void shouldDefaultItemsToEmptyList() {
        ChecklistCreateDTO dto = new ChecklistCreateDTO();
        assertNotNull(dto.getItems());
        assertTrue(dto.getItems().isEmpty());
    }

    @Test
    void shouldSetItems() {
        ChecklistCreateDTO dto = new ChecklistCreateDTO();

        ChecklistItemDTO item = new ChecklistItemDTO();
        item.setDescription("Test item");
        item.setItemOrder(1);
        dto.setItems(List.of(item));

        assertEquals(1, dto.getItems().size());
        assertEquals("Test item", dto.getItems().get(0).getDescription());
    }

    @Test
    void shouldResolveAllValidationMessages_whenFieldsAreInvalid() {
        ChecklistCreateDTO missing = new ChecklistCreateDTO();
        ChecklistCreateDTO tooLong = new ChecklistCreateDTO();
        tooLong.setCode("x".repeat(21));
        tooLong.setInspectorName("x".repeat(101));
        tooLong.setCheckDate(LocalDateTime.now());
        tooLong.setObservations("x".repeat(2001));
        ChecklistItemDTO missingItem = new ChecklistItemDTO();
        ChecklistItemDTO tooLongItem = new ChecklistItemDTO();
        tooLongItem.setDescription("x".repeat(256));
        tooLongItem.setObservations("x".repeat(2001));
        tooLongItem.setItemOrder(1);

        List<String> messages = new ArrayList<>();
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            for (Object dto : List.of(missing, tooLong, missingItem, tooLongItem)) {
                validator.validate(dto).stream()
                        .map(ConstraintViolation::getMessage)
                        .forEach(messages::add);
            }
        }

        assertEquals(10, messages.size());
        assertEquals(List.of(), messages.stream().filter(m -> m.startsWith("{")).toList());
    }
}
