package sped.compare.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class Dates {

    private static final DateTimeFormatter SPED = DateTimeFormatter.ofPattern("ddMMyyyy");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final LocalDate EXCEL_EPOCH = LocalDate.of(1899, 12, 30);

    private Dates() {
    }

    public static LocalDate fromSped(String amount) {
        if (amount == null || amount.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(amount.trim(), SPED);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static LocalDate fromCell(Object amount) {
        if (amount instanceof Number n && n.doubleValue() > 0) {
            return EXCEL_EPOCH.plusDays((long) n.doubleValue());
        }
        if (amount instanceof String s && !s.isBlank()) {
            try {
                return LocalDate.parse(s.trim(), DISPLAY);
            } catch (DateTimeParseException e) {
                return null;
            }
        }
        return null;
    }

    public static String format(LocalDate date) {
        return date == null ? "" : DISPLAY.format(date);
    }
}
