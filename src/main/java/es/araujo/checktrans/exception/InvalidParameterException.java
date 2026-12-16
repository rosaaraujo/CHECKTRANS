package es.araujo.checktrans.exception;

public class InvalidParameterException extends RuntimeException {

    public InvalidParameterException(String name) {
        super("El valor de '" + name + "' no es v\u00e1lido");
    }

    public InvalidParameterException(String name, String reason) {
        super("El valor de '" + name + "' no es v\u00e1lido: " + reason);
    }
}
