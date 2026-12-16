package es.araujo.checktrans.dto;

import es.araujo.checktrans.domain.enums.PdfPieceType;
import java.util.List;

public record PdfPartDTO(PdfPieceType type, String phase, String code, String label, String icon,
                         int width, int height, List<String> rows) {
}
