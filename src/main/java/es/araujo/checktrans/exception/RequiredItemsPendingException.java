package es.araujo.checktrans.exception;

import java.util.List;

public class RequiredItemsPendingException extends RuntimeException {

    public RequiredItemsPendingException(List<String> descriptions) {
        super("Faltan elementos obligatorios por responder: " + String.join(", ", descriptions));
    }
}
