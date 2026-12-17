package es.araujo.checktrans.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record InspectionCompleteDTO(
        @NotNull(message = "El id de la ejecuci\u00f3n es obligatorio")
        Long id,
        @NotBlank(message = "El c\u00f3digo de la inspecci\u00f3n es obligatorio")
        String inspection,
        LocalDateTime updatedAt) {
}
