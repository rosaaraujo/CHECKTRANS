package es.araujo.checktrans.exception;

public class ChecklistInUseException extends RuntimeException {

    public ChecklistInUseException() {
        super("No se puede eliminar la lista porque tiene ejecuciones asociadas");
    }
}
