package es.araujo.checktrans.exception;

public class ConcurrentChecklistChangeException extends RuntimeException {

    public ConcurrentChecklistChangeException() {
        super("Otra persona ha guardado la lista mientras la editaba. "
                + "Recargue la p\u00e1gina para ver sus cambios antes de guardar.");
    }
}
