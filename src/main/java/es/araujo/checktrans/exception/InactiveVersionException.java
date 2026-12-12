package es.araujo.checktrans.exception;

public class InactiveVersionException extends RuntimeException {

    public InactiveVersionException() {
        super("Solo se pueden modificar las fases e items de la versi\u00f3n activa");
    }
}
