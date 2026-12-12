package es.araujo.checktrans.exception;

import java.util.Map;

public class DuplicateCodeException extends RuntimeException {

    private static final Map<String, String> RESOURCE_NAMES = Map.of(
            "Template", "una plantilla",
            "Phase", "una fase",
            "Item", "un item",
            "Header", "una cabecera",
            "Checklist", "una lista de chequeo");

    public DuplicateCodeException(String code) {
        this("Checklist", code);
    }

    public DuplicateCodeException(String resourceName, String code) {
        super("Ya existe " + RESOURCE_NAMES.getOrDefault(resourceName, "un registro")
                + " con el c\u00f3digo '" + code + "'");
    }
}
