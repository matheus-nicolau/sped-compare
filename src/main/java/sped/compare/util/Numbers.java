package sped.compare.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class Numbers {

    public static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    private static final Locale PT_BR = Locale.of("pt", "BR");

    private Numbers() {
    }

    public static BigDecimal fromSped(String amount) {
        if (amount == null || amount.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(amount.trim().replace(".", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    public static BigDecimal fromCell(Object amount) {
        if (amount instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue()).setScale(2, RoundingMode.HALF_UP);
        }
        if (amount instanceof String s && !s.isBlank()) {
            String t = s.trim();
            if (t.contains(",")) {
                return fromSped(t);
            }
            try {
                return new BigDecimal(t).setScale(2, RoundingMode.HALF_UP);
            } catch (NumberFormatException e) {
                return BigDecimal.ZERO;
            }
        }
        return BigDecimal.ZERO;
    }

    public static boolean equal(BigDecimal a, BigDecimal b) {
        return a.subtract(b).abs().compareTo(TOLERANCE) <= 0;
    }

    public static String format(BigDecimal amount) {
        if (amount == null) {
            return "";
        }
        DecimalFormat df = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(PT_BR));
        return df.format(amount);
    }

    public static BigDecimal fromSearch(String text) {
        String t = text.trim();
        if (!t.matches("[0-9.,]+") || !t.matches(".*[0-9].*")) {
            return null;
        }
        if (t.contains(",")) {
            return fromSped(t);
        }
        if (t.matches("\\d{1,3}(\\.\\d{3})+")) {
            return new BigDecimal(t.replace(".", ""));
        }
        try {
            return new BigDecimal(t);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
