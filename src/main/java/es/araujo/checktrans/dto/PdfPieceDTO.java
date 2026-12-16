package es.araujo.checktrans.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import es.araujo.checktrans.domain.enums.PdfPieceType;
import java.util.Locale;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PdfPieceDTO(PdfPieceType type, String phase, String code, int page,
                          double x, double y, double width, double height,
                          String text, PdfPieceStyleDTO style) {

    private static final double MILLIMETRES_PER_POINT = 25.4 / 72;

    public PdfPieceStyleDTO look() {
        return style == null ? PdfPieceStyleDTO.NONE : style;
    }

    public PdfPieceDTO withCode(String newCode) {
        return new PdfPieceDTO(type, phase, newCode, page, x, y, width, height, text, style);
    }

    public boolean drawnAsShape() {
        return type == PdfPieceType.LINE || type == PdfPieceType.BOX;
    }

    public String shape() {
        double points = look().borderPoints(1);
        double thickness = points * MILLIMETRES_PER_POINT;
        if (type == PdfPieceType.BOX) {
            return area(x, y, width - 2 * thickness, height - 2 * thickness) + look().frame(1);
        }
        boolean horizontal = width >= height;
        return (horizontal ? area(x, y + (height - thickness) / 2, width, thickness)
                : area(x + (width - thickness) / 2, y, thickness, height))
                + "; background-color: " + look().lineColor();
    }

    private static String area(double left, double top, double width, double height) {
        return String.format(Locale.ROOT, "left: %.2fmm; top: %.2fmm; width: %.2fmm; height: %.2fmm",
                left, top, width, height);
    }
}
