package es.araujo.checktrans.exception;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException() {
        super("Cambio de estado no permitido para la ejecuci\u00f3n");
    }
}
