package sped.compare.util;

public final class TextUtils {

    private TextUtils() {
    }

    public static String stripLeadingZeros(String amount) {
        if (amount == null) {
            return "";
        }
        String t = amount.trim().replaceFirst("^0+", "");
        return t;
    }

    public static String digits(String amount) {
        return amount == null ? "" : amount.replaceAll("\\D", "");
    }

    public static String fromCell(Object amount) {
        if (amount == null) {
            return "";
        }
        if (amount instanceof Number n) {
            double d = n.doubleValue();
            if (d == Math.rint(d) && !Double.isInfinite(d)) {
                return Long.toString((long) d);
            }
            return Double.toString(d);
        }
        return amount.toString().trim();
    }
}
