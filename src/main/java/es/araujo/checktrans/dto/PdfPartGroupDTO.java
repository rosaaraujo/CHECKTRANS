package es.araujo.checktrans.dto;

import java.util.List;

public record PdfPartGroupDTO(String name, List<PdfPartDTO> parts) {
}
