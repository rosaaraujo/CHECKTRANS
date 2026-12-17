package es.araujo.checktrans.dto;

import java.util.Locale;

public record PdfPhotoDTO(String id, String description, float width, float height, byte[] content) {

    public String fit(int maxWidth, int maxHeight) {
        float scale = Math.min(maxWidth / width, maxHeight / height);
        return String.format(Locale.ROOT, "width: %.1fmm; height: %.1fmm", width * scale, height * scale);
    }
}
