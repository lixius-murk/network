package network.utils;

import java.util.Locale;

public class Format {
    private Format() {
    }

    public static String number(double value) {
        if (Double.isInfinite(value)) {
            return "∞";
        }
        if (Double.isNaN(value)) {
            return "—";
        }
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return fixed(value, 1);
    }

    public static String fixed(double value, int digits) {
        return String.format(Locale.ROOT, "%." + digits + "f", value);
    }

    //empty value, "inf" or "∞" means unlimited capacity
    public static double capacity(String text) {
        String value = text.trim().toLowerCase();
        if (value.isEmpty() || value.equals("inf") || value.equals("∞")) {
            return Double.POSITIVE_INFINITY;
        }
        try {
            double capacity = Double.parseDouble(value.replace(',', '.'));
            if (Double.isNaN(capacity) || capacity <= 0) {
                throw new IllegalArgumentException("Ёмкость должна быть больше 0");
            }
            return capacity;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Некорректное число: " + text);
        }
    }
}
