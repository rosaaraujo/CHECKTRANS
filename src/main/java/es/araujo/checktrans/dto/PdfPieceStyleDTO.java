package es.araujo.checktrans.dto;

import java.util.Locale;

public record PdfPieceStyleDTO(Double size, Boolean bold, String color, String align, Double border,
                               String background, Boolean label) {

    public static final PdfPieceStyleDTO NONE = new PdfPieceStyleDTO(null, null, null, null, null, null, null);

    private static final String DEFAULT_LINE = "#1e3c78";

    private static final double MILLIMETRES_PER_POINT = 25.4 / 72;

    public boolean hidesLabel() {
        return Boolean.FALSE.equals(label);
    }

    public double borderPoints(double byDefault) {
        return border == null ? byDefault : border;
    }

    public double borderMillimetres() {
        return borderPoints(0) * MILLIMETRES_PER_POINT;
    }

    public String lineColor() {
        return color == null ? DEFAULT_LINE : color;
    }

    public String text(boolean boldByDefault) {
        StringBuilder css = new StringBuilder("; font-weight: ")
                .append((bold == null ? boldByDefault : bold) ? "bold" : "normal");
        if (align != null) {
            css.append("; text-align: ").append(align.toLowerCase(Locale.ROOT));
        }
        if (color != null) {
            css.append("; color: ").append(color);
        }
        return css.toString();
    }

    public String frame(double borderByDefault) {
        StringBuilder css = new StringBuilder();
        double points = borderPoints(borderByDefault);
        if (points > 0) {
            css.append(String.format(Locale.ROOT, "; border: %.1fpt solid %s", points, lineColor()));
        }
        if (background != null) {
            css.append("; background-color: ").append(background);
        }
        return css.toString();
    }
}
