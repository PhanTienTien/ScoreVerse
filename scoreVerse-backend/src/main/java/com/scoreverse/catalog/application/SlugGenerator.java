package com.scoreverse.catalog.application;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SlugGenerator {

    private static final Pattern NON_LATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]");

    private SlugGenerator() {
    }

    public static String fromTitle(String title) {
        String normalized = Normalizer.normalize(title.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        normalized = normalized.replaceAll("\\p{M}", "");
        normalized = WHITESPACE.matcher(normalized).replaceAll("-");
        normalized = NON_LATIN.matcher(normalized).replaceAll("");
        normalized = normalized.replaceAll("-{2,}", "-");
        if (normalized.startsWith("-")) {
            normalized = normalized.substring(1);
        }
        if (normalized.endsWith("-")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized.isBlank() ? "product" : normalized;
    }

    public static String ensureUnique(String baseSlug, int attempt) {
        if (attempt <= 0) {
            return baseSlug;
        }
        return baseSlug + "-" + attempt;
    }
}
