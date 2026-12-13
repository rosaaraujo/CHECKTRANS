package es.araujo.checktrans.exception;

import java.util.Map;

public class TemplateContentException extends RuntimeException {

    private final transient Map<String, String> errors;

    public TemplateContentException(Map<String, String> errors) {
        super("La plantilla tiene datos no válidos");
        this.errors = errors;
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
