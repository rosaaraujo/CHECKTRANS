package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.enums.PdfPieceType;
import es.araujo.checktrans.dto.PdfPartDTO;
import es.araujo.checktrans.dto.PdfPieceDTO;

record PdfPartKey(PdfPieceType type, String phase, String code) {

    static PdfPartKey of(PdfPartDTO part) {
        return new PdfPartKey(part.type(), part.phase(), part.code());
    }

    static PdfPartKey of(PdfPieceDTO piece) {
        return new PdfPartKey(piece.type(), piece.phase(), piece.code());
    }

    PdfPartKey table() {
        return new PdfPartKey(PdfPieceType.PHASE_TABLE, phase, null);
    }
}
