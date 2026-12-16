package es.araujo.checktrans.controller;

import es.araujo.checktrans.dto.ExcelFileDTO;
import es.araujo.checktrans.dto.PdfFileDTO;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

final class FileResponse {

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private FileResponse() {
    }

    static ResponseEntity<byte[]> of(PdfFileDTO pdf) {
        return download(pdf.name(), pdf.content(), MediaType.APPLICATION_PDF);
    }

    static ResponseEntity<byte[]> of(ExcelFileDTO excel) {
        return download(excel.name(), excel.content(), XLSX);
    }

    private static ResponseEntity<byte[]> download(String name, byte[] content, MediaType type) {
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name).build().toString())
                .body(content);
    }
}
