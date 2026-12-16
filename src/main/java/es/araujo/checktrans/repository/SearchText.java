package es.araujo.checktrans.repository;

import java.text.Normalizer;
import java.util.Locale;

public final class SearchText {

    static final String ACCENTED = "ÁÀÄÂÉÈËÊÍÌÏÎ"
            + "ÓÒÖÔÚÙÜÛ"
            + "áàäâéèëêíìïî"
            + "óòöôúùüû";

    static final String PLAIN = "AAAAEEEEIIIIOOOOUUUUaaaaeeeeiiiioooouuuu";

    public static final String FOLD = "lower(translate(";

    public static final String LIKE = ", '" + ACCENTED + "', '" + PLAIN + "')) like ";

    public static final String ESCAPE = " escape '!' ";

    private SearchText() {
    }

    public static String pattern(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        StringBuilder pattern = new StringBuilder("%");
        for (char c : Normalizer.normalize(text.trim(), Normalizer.Form.NFC).toCharArray()) {
            int accent = ACCENTED.indexOf(c);
            if (c == '!' || c == '%' || c == '_') {
                pattern.append('!');
            }
            pattern.append(accent >= 0 ? PLAIN.charAt(accent) : c);
        }
        return pattern.append('%').toString().toLowerCase(Locale.ROOT);
    }
}
