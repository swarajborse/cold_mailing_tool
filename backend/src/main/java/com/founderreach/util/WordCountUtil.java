package com.founderreach.util;

public final class WordCountUtil {

    private WordCountUtil() {
    }

    public static int countWords(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        String trimmed = text.trim();
        return trimmed.split("\\s+").length;
    }
}
