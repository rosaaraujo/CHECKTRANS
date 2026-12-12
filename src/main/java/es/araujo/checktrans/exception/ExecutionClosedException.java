package es.araujo.checktrans.exception;

public class ExecutionClosedException extends RuntimeException {

    public ExecutionClosedException() {
        super("La ejecuci\u00f3n ya est\u00e1 completada y no se puede modificar");
    }
}
