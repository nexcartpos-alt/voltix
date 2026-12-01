package com.voltix.model;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parsing and formatting of engineering-notation values such as 4.7k, 100n, 0.1u, 2.2meg. */
public final class EngineeringValue {
    private static final Pattern P = Pattern.compile(
            "^([+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?)\\s*(meg|[pnuµmkKMG])?$");
    private static final String[] PREFIXES = {"p", "n", "µ", "m", "", "k", "M", "G"};

    private EngineeringValue() {}

    /** @throws NumberFormatException if the text is not a finite number */
    public static double parse(String text, String unit) {
        String s = text.trim();
        for (String u : new String[]{"ohms", "ohm", "Ω"}) {
            if (s.toLowerCase(Locale.ROOT).endsWith(u.toLowerCase(Locale.ROOT))) { s = s.substring(0, s.length() - u.length()).trim(); break; }
        }
        if (!unit.isEmpty() && !unit.equals("Ω") && s.endsWith(unit)) s = s.substring(0, s.length() - unit.length()).trim();
        Matcher m = P.matcher(s);
        if (!m.matches()) throw new NumberFormatException("Not a valid value: " + text);
        double v = Double.parseDouble(m.group(1));
        String p = m.group(2);
        if (p != null) {
            v *= switch (p) {
                case "p" -> 1e-12; case "n" -> 1e-9; case "u", "µ" -> 1e-6; case "m" -> 1e-3;
                case "k", "K" -> 1e3; case "M", "meg" -> 1e6; case "G" -> 1e9; default -> 1;
            };
        }
        if (!Double.isFinite(v)) throw new NumberFormatException("Value must be finite");
        return v;
    }

    /** Component-value format: unitless values (ratios, fractions) are shown as plain numbers. */
    public static String format(double v, String unit) {
        if (Double.isNaN(v)) return "";
        if (unit.isEmpty()) {
            if (v == 0) return "0";
            return String.format(Locale.ROOT, "%.4f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return formatSi(v, unit);
    }

    /** Always uses an SI prefix (e.g. 0.0021 A → "2.1 mA"). */
    public static String formatSi(double v, String unit) {
        if (Double.isNaN(v)) return "";
        if (v == 0) return ("0 " + unit).trim();
        if (Math.abs(v) < 1e-13) return ("0 " + unit).trim();
        int idx = 4;
        double scaled = v;
        while (Math.abs(scaled) >= 999.5 && idx < PREFIXES.length - 1) { scaled /= 1000; idx++; }
        while (Math.abs(scaled) < 1 && idx > 0) { scaled *= 1000; idx--; }
        String num = String.format(Locale.ROOT, "%.3f", scaled).replaceAll("0+$", "").replaceAll("\\.$", "");
        return (num + " " + PREFIXES[idx] + unit).trim();
    }
}
