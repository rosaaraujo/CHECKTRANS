package es.araujo.checktrans.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CharacteristicDTO {

    @NotBlank(message = "El nombre de la caracter\u00edstica es obligatorio")
    @Size(max = 200, message = "El nombre no puede tener m\u00e1s de 200 caracteres")
    private String name;

    @NotBlank(message = "El tipo es obligatorio")
    @Pattern(regexp = "TEXT|NUMBER|DATE|SELECT", message = "Tipo no v\u00e1lido")
    private String type;

    @Size(max = 4000, message = "Las opciones no pueden tener m\u00e1s de 4000 caracteres")
    private String options;

    private boolean required;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getOptions() {
        return options;
    }

    public void setOptions(String options) {
        this.options = options;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }
}
