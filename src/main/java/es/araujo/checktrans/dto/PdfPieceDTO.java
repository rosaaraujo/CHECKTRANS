package es.araujo.checktrans.dto;

import es.araujo.checktrans.domain.enums.PdfPieceType;

public record PdfPieceDTO(PdfPieceType type, String phase, String code, int page,
                          double x, double y, double width, double height) {
}
