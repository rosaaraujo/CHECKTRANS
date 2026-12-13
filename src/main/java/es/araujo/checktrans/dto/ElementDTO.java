package es.araujo.checktrans.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class ElementDTO {

    @NotBlank(message = "El nombre del elemento es obligatorio")
    @Size(max = 200, message = "El nombre no puede tener m\u00e1s de 200 caracteres")
    private String name;

    @NotNull
    private List<@NotNull @Valid CharacteristicDTO> characteristics = new ArrayList<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<CharacteristicDTO> getCharacteristics() {
        return characteristics;
    }

    public void setCharacteristics(List<CharacteristicDTO> characteristics) {
        this.characteristics = characteristics;
    }
}
