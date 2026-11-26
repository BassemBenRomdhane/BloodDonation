package tn.blooddonation.common.util;

import java.util.List;

/**
 * Minimal CSV builder. Semicolon separator + UTF-8 BOM so French/Arabic-locale Excel opens it correctly.
 * Cells starting with = + - @ are prefixed with ' to prevent CSV (formula) injection.
 */
public final class CsvWriter {
    private static final char SEP = ';';
    private final StringBuilder sb = new StringBuilder("\uFEFF");

    public CsvWriter row(List<?> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(SEP);
            sb.append(cell(cells.get(i)));
        }
        sb.append("\r\n");
        return this;
    }

    static String cell(Object o) {
        if (o == null) return "";
        String s = o.toString();
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        if (s.indexOf(SEP) >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0)
            s = "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }

    @Override public String toString() { return sb.toString(); }
}
