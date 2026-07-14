package com.vgctopcut.parsing;

import org.apache.commons.lang3.StringUtils;

/** Accent-stripped, alphanumeric-only, lowercased form of a string, used for fuzzy/insensitive name matching. */
public final class TextNormalizer {
    private TextNormalizer() {}

    /**
     * @param s input string
     * @return {@code s} with accents stripped, non-alphanumeric characters removed, and lowercased
     */
    public static String norm(String s) {
        String stripped = StringUtils.stripAccents(s);
        StringBuilder sb = new StringBuilder();
        for (char c : stripped.toCharArray()) {
            if (Character.isLetterOrDigit(c)) sb.append(Character.toLowerCase(c));
        }
        return sb.toString();
    }
}
