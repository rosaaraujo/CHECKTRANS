package es.araujo.checktrans.exception;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class DuplicateCodeExceptionTest {

    @Test
    void shouldCreateWithCode() {
        DuplicateCodeException ex = new DuplicateCodeException("CT-001");

        assertEquals("Ya existe una lista de chequeo con el c\u00f3digo 'CT-001'", ex.getMessage());
    }

    @Test
    void shouldNameResourceInSpanish_whenCodeIsDuplicated() {
        Map<String, String> expected = Map.of(
                "Template", "una plantilla",
                "Phase", "una fase",
                "Item", "un item",
                "Header", "una cabecera",
                "Checklist", "una lista de chequeo");

        expected.forEach((resource, name) -> assertEquals(
                "Ya existe " + name + " con el c\u00f3digo 'A1'",
                new DuplicateCodeException(resource, "A1").getMessage()));
    }
}
