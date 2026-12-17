package es.araujo.checktrans.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.dhatim.fastexcel.HyperLink;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;

class ExcelSheet {

    static final String GREEN = "198754";

    static final String RED = "C02020";

    static final String GREY = "6C757D";

    private static final String BLUE = "0B5ED7";

    private static final String TITLE_BACKGROUND = "1E3C78";

    private static final String TITLE_COLOR = "FFFFFF";

    private static final String DATE_FORMAT = "dd/mm/yyyy";

    private static final String DATE_TIME_FORMAT = "dd/mm/yyyy hh:mm";

    private static final int MAX_TEXT = 32000;

    private final Worksheet sheet;

    private final int columns;

    private int row;

    private int column;

    ExcelSheet(Workbook workbook, String name, List<Column> columns) {
        this.sheet = workbook.newWorksheet(name);
        this.columns = columns.size();
        for (Column title : columns) {
            sheet.width(column, title.width());
            sheet.value(0, column, clean(title.name()));
            sheet.style(0, column).bold().fontColor(TITLE_COLOR).fillColor(TITLE_BACKGROUND).set();
            column++;
        }
        sheet.freezePane(0, 1);
    }

    ExcelSheet newRow() {
        row++;
        column = 0;
        return this;
    }

    ExcelSheet skip() {
        column++;
        return this;
    }

    ExcelSheet text(String value) {
        if (value != null && !value.isEmpty()) {
            sheet.value(row, column, clean(value));
        }
        return skip();
    }

    ExcelSheet colored(String value, String color, boolean bold) {
        sheet.value(row, column, clean(value));
        if (bold) {
            sheet.style(row, column).bold().fontColor(color).set();
        } else {
            sheet.style(row, column).fontColor(color).set();
        }
        return skip();
    }

    ExcelSheet number(Number value) {
        if (value != null) {
            sheet.value(row, column, value);
        }
        return skip();
    }

    ExcelSheet dateTime(LocalDateTime value) {
        if (value != null) {
            sheet.value(row, column, value.withSecond(0).withNano(0));
            sheet.style(row, column).format(DATE_TIME_FORMAT).set();
        }
        return skip();
    }

    ExcelSheet link(String value, String url) {
        sheet.hyperlink(row, column, new HyperLink(url, value));
        sheet.style(row, column).fontColor(BLUE).underlined().set();
        return skip();
    }

    ExcelSheet typed(String type, String value) {
        if (value == null) {
            return skip();
        }
        try {
            if ("NUMBER".equals(type)) {
                return number(new BigDecimal(value.trim().replace(',', '.')));
            }
            if ("DATE".equals(type)) {
                LocalDate date = LocalDate.parse(value);
                sheet.value(row, column, date);
                sheet.style(row, column).format(DATE_FORMAT).set();
                return skip();
            }
        } catch (NumberFormatException | DateTimeParseException e) {
            return text(value);
        }
        return text(value);
    }

    void finish() {
        sheet.setAutoFilter(0, 0, row, columns - 1);
    }

    private static String clean(String value) {
        StringBuilder text = new StringBuilder();
        value.codePoints()
                .filter(c -> c == '\t' || c == '\n' || c >= 0x20 && c < 0xD800 || c > 0xDFFF && c < 0xFFFE || c > 0xFFFF)
                .limit(MAX_TEXT / 2)
                .forEach(text::appendCodePoint);
        return text.toString();
    }

    record Column(String name, double width) {
    }
}
