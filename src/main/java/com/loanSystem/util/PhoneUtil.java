package com.loanSystem.util;

public final class PhoneUtil {

    private PhoneUtil() {}

    /**
     * Normalizes user input into a consistent "E.164-ish" format:
     * - trims
     * - removes spaces, dashes, parentheses
     * - converts leading 00 -> +
     * - ensures a single leading +
     */
    public static String normalize(String input) {
        if (input == null) return null;
        String trimmed = input.trim();
        if (trimmed.isEmpty()) return trimmed;

        String cleaned = trimmed.replaceAll("[\\s\\-()]", "");
        if (cleaned.startsWith("00")) cleaned = "+" + cleaned.substring(2);
        if (!cleaned.startsWith("+")) cleaned = "+" + cleaned;
        cleaned = "+" + cleaned.substring(1).replace("+", "");
        return cleaned;
    }
}

