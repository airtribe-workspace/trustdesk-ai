package com.trustdesk.service;

import java.util.Locale;

final class TextMatcher {
    private TextMatcher() {}

    static boolean containsAny(String text, String... terms) {
        String normalized = text.toLowerCase(Locale.ROOT);
        for (String term : terms) {
            if (normalized.contains(term)) return true;
        }
        return false;
    }
}
