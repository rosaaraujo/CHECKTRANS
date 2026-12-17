package es.araujo.checktrans.domain.enums;

public enum PdfPieceType {
    LIST_NAME,
    LIST_CODE,
    LIST_VERSION,
    EXECUTION_NUMBER,
    EXECUTION_STATUS,
    EXECUTION_START,
    EXECUTION_END,
    HEADER,
    PHASE_INSPECTOR,
    PHASE_DATE,
    PHASE_OBSERVATIONS,
    PHASE_TABLE,
    ITEM,
    ELEMENT_TABLE,
    TEXT,
    LINE,
    BOX,
    IMAGE;

    public boolean needsPhase() {
        return switch (this) {
            case PHASE_INSPECTOR, PHASE_DATE, PHASE_OBSERVATIONS, PHASE_TABLE, ITEM, ELEMENT_TABLE -> true;
            default -> false;
        };
    }

    public boolean isFixed() {
        return this == TEXT || this == LINE || this == BOX || this == IMAGE;
    }

    public boolean needsCode() {
        return this == HEADER || this == ITEM || this == ELEMENT_TABLE || this == IMAGE;
    }
}
