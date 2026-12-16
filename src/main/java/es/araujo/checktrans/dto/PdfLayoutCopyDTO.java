package es.araujo.checktrans.dto;

public record PdfLayoutCopyDTO(PdfLayoutDTO layout, String source, int copied, int discarded) {
}
