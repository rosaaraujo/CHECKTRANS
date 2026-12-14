package es.araujo.checktrans.exception;

public class UserRuleException extends RuntimeException {

    private final String field;

    public UserRuleException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
