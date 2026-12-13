package es.araujo.checktrans.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record ExecutionCreateDTO(
        @NotNull(message = "El id de la lista es obligatorio")
        Long checklistId,
        @NotBlank(message = "El inspector es obligatorio")
        @Size(max = 100, message = "El nombre del inspector no puede tener m\u00e1s de 100 caracteres")
        String inspector,
        Map<String, String> headers) {
}
