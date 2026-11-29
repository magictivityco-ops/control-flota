package com.camiones.service;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatos de número, dinero y fecha (México). */
public final class Formato {

    public static final Locale MX = Locale.forLanguageTag("es-MX");
    public static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final DecimalFormat NUM = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(MX));
    private static final DecimalFormat DINERO = new DecimalFormat("$#,##0.00;-$#,##0.00", DecimalFormatSymbols.getInstance(MX));
    private static final NumberFormat PARSE = NumberFormat.getNumberInstance(MX);

    private Formato() {}

    public static String num(double v) {
        return NUM.format(v);
    }

    public static String dinero(double v) {
        return DINERO.format(v);
    }

    public static String fecha(LocalDate d) {
        return d == null ? "" : FECHA.format(d);
    }

    /** Acepta "1,234.5", "1234.5" o "$1,234". Vacío = 0. */
    public static double parse(String s) throws ParseException {
        if (s == null) return 0;
        String t = s.replace("$", "").replace(" ", "").trim();
        if (t.isEmpty()) return 0;
        java.text.ParsePosition pos = new java.text.ParsePosition(0);
        Number n = PARSE.parse(t, pos);
        if (n == null || pos.getIndex() != t.length()) throw new ParseException(s, pos.getErrorIndex());
        return n.doubleValue();
    }
}
