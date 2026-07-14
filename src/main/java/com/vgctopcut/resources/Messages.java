package com.vgctopcut.resources;

import java.util.Locale;
import java.util.ResourceBundle;

/** Looks up user-facing strings (GUI labels, dialogs, log/error messages) from {@code messages.properties}. */
public final class Messages {
    private static final ResourceBundle BUNDLE = ResourceBundle.getBundle("messages");

    private Messages() {}

    /**
     * @param key message key in {@code messages.properties}
     * @return the raw message text for {@code key}
     * @throws java.util.MissingResourceException if no message exists for {@code key}
     */
    public static String get(String key) {
        return BUNDLE.getString(key);
    }

    /**
     * @param key  message key in {@code messages.properties}, whose value is a {@link String#format} pattern
     * @param args arguments substituted into the pattern's {@code %s}/{@code %d}/{@code %.2f}-style placeholders
     * @return the formatted message, using {@link Locale#ROOT} so numeric formatting doesn't vary with the default locale
     * @throws java.util.MissingResourceException if no message exists for {@code key}
     */
    public static String get(String key, Object... args) {
        return String.format(Locale.ROOT, BUNDLE.getString(key), args);
    }
}
