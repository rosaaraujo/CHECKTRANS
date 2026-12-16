package es.araujo.checktrans.dto;

public record PdfBlockDTO(String title, String label, PdfCellDTO value, String observations, PdfTableDTO table,
                          boolean heading) {

    public static PdfBlockDTO text(String title, String label, PdfCellDTO value, String observations) {
        return new PdfBlockDTO(title, label, value, observations, null, false);
    }

    public static PdfBlockDTO table(String title, String label, PdfTableDTO table) {
        return new PdfBlockDTO(title, label, null, null, table, false);
    }

    public PdfBlockDTO withoutLabel() {
        return new PdfBlockDTO(title, null, value, observations, table, heading);
    }

    public boolean hasImage() {
        return value != null && value.hasImage();
    }
}
