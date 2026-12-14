package es.araujo.checktrans.domain.enums;

public enum UserRole {
    ADMIN("Administrador"),
    INSPECTOR("Inspector"),
    VIEWER("Consulta");

    private final String label;

    UserRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
