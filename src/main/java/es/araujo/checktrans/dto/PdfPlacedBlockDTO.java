package es.araujo.checktrans.dto;

import java.util.Locale;

public record PdfPlacedBlockDTO(PdfPieceDTO piece, PdfBlockDTO block, double fontSize, double textHeight, int rows,
                                boolean cut) {

    public static final double HORIZONTAL_PADDING = 1.2;

    public static final double VERTICAL_PADDING = 0.6;

    public static double innerWidth(PdfPieceDTO piece) {
        return Math.max(1, piece.width() - 2 * (HORIZONTAL_PADDING + piece.look().borderMillimetres()));
    }

    public static double innerHeight(PdfPieceDTO piece) {
        return Math.max(1, piece.height() - 2 * (VERTICAL_PADDING + piece.look().borderMillimetres()));
    }

    public String position() {
        return String.format(Locale.ROOT, "left: %.2fmm; top: %.2fmm; width: %.2fmm; height: %.2fmm; font-size: %.1fpt",
                piece.x(), piece.y(), innerWidth(piece), innerHeight(piece), fontSize)
                + piece.look().text(block.heading()) + piece.look().frame(0);
    }

    public boolean colored() {
        return piece.look().color() != null;
    }

    public String textBox() {
        return String.format(Locale.ROOT, "height: %.2fmm; overflow: hidden", textHeight);
    }

    public double contentWidth() {
        return innerWidth(piece);
    }

    public double imageHeight() {
        double credit = block.value().credit() == null ? 0 : 3.5;
        return Math.max(3, innerHeight(piece) - textHeight - credit - 1.2);
    }
}
