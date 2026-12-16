package es.araujo.checktrans.dto;

import java.util.Locale;

public record PdfCellDTO(String text, String style, String note, String link,
                         String image, float imageWidth, float imageHeight, String credit) {

    private static final double THUMBNAIL = 38;

    private static final double FULL_SIZE = 9.5;

    private static final double RESULT_SHARE = 0.24;

    public static PdfCellDTO of(String text) {
        return new PdfCellDTO(text, null, null, null, null, 0, 0, null);
    }

    public static PdfCellDTO styled(String text, String style) {
        return new PdfCellDTO(text, style, null, null, null, 0, 0, null);
    }

    public boolean hasImage() {
        return image != null;
    }

    public String thumbnail(double tableWidth, double fontSize) {
        double side = THUMBNAIL * fontSize / FULL_SIZE;
        return fit(Math.min(side, Math.max(5, tableWidth * RESULT_SHARE - 3)), side);
    }

    public String fit(double maxWidth, double maxHeight) {
        double scale = Math.min(maxWidth / imageWidth, maxHeight / imageHeight);
        return String.format(Locale.ROOT, "width: %.1fmm; height: %.1fmm", imageWidth * scale, imageHeight * scale);
    }
}
