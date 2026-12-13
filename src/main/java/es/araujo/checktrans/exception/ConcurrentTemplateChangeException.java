package es.araujo.checktrans.exception;

public class ConcurrentTemplateChangeException extends RuntimeException {

    public ConcurrentTemplateChangeException() {
        super("Otra persona ha guardado la plantilla mientras la editaba. "
                + "Recargue la página para ver sus cambios antes de guardar.");
    }
}
