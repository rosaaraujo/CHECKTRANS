package es.araujo.checktrans.dto;

import java.util.List;

public record PdfTableDTO(List<Column> columns, List<List<PdfCellDTO>> rows) {

    public record Column(String name, Integer width) {
    }
}
