package com.founderreach.util;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class TextNormalizationUtil {

    private static final Set<String> STOP_WORDS = Set.of(
            "and", "the", "for", "with", "that", "this", "from", "into", "your", "their",
            "across", "using", "built", "based", "india", "indian", "platform", "company",
            "startup", "solutions", "services", "helps", "enabling", "helping", "team"
    );

    private TextNormalizationUtil() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizeCity(String location) {
        String norm = normalize(location);
        if (norm.contains("bangalore")) {
            norm = norm.replace("bangalore", "bengaluru");
        }
        if (norm.contains("gurgaon")) {
            norm = norm.replace("gurgaon", "gurugram");
        }
        if (norm.contains("new delhi") || norm.contains("ncr")) {
            norm = norm + " delhi";
        }
        return norm;
    }

    public static Set<String> tokenizeMeaningful(String text) {
        if (text == null || text.isBlank()) {
            return Collections.emptySet();
        }
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^a-z0-9+#.]+"))
                .map(String::trim)
                .filter(token -> token.length() >= 2 && !STOP_WORDS.contains(token))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public static String displayOrUnavailable(String value) {
        return (value == null || value.isBlank()) ? "Not publicly available" : value.trim();
    }

    public static String nullIfBlank(String value) {
        if (value == null) {
            return null;
        }
        String sanitized = sanitizeForPostgres(value).trim();
        return sanitized.isEmpty() ? null : sanitized;
    }

    public static String sanitizeForPostgres(String value) {
        if (value == null) {
            return null;
        }
        // PostgreSQL UTF8 text columns strictly reject 0x00 (NUL) bytes and control characters
        return value
                .replace("\u0000", "")
                .replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]", "");
    }

    public static String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
