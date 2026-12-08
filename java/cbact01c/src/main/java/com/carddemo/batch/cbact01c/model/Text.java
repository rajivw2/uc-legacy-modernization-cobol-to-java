package com.carddemo.batch.cbact01c.model;

/** Helpers for fixed-width alphanumeric ({@code PIC X}) and unsigned numeric ({@code PIC 9}) fields. */
final class Text {

    private Text() {
    }

    static String fixed(String s, int length) {
        if (s.length() >= length) {
            return s.substring(0, length);
        }
        return s + " ".repeat(length - s.length());
    }

    static String unsigned(long value, int digits) {
        String text = Long.toString(value);
        if (text.length() > digits) {
            return text.substring(text.length() - digits);
        }
        return "0".repeat(digits - text.length()) + text;
    }
}
