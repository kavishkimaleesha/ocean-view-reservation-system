package com.oceanview.app.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class Validation {

    public static void requireNonBlank(String v, String field) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(field + " is required.");
    }

    public static void requirePhoneLike(String v, String field) {
        requireNonBlank(v, field);
        String cleaned = v.replace(" ", "");
        if (!cleaned.matches("[+]?\\d{7,15}")) throw new IllegalArgumentException(field + " must be 7-15 digits.");
    }

    public static LocalDate parseDate(String v, String field) {
        requireNonBlank(v, field);
        try { return LocalDate.parse(v); }
        catch (DateTimeParseException e) { throw new IllegalArgumentException(field + " must be YYYY-MM-DD."); }
    }

    public static long nights(LocalDate in, LocalDate out) {
        long days = java.time.temporal.ChronoUnit.DAYS.between(in, out);
        if (days <= 0) throw new IllegalArgumentException("Check-out date must be after check-in date.");
        return days;
    }
}
