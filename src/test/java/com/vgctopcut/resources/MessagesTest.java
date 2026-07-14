package com.vgctopcut.resources;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MessagesTest {

    @Test
    void getReturnsRawMessageWithNoArgs() {
        assertEquals("Error", Messages.get("gui.dialog.errorTitle"));
    }

    @Test
    void getWithArgsInterpolatesPlaceholders() {
        String message = Messages.get("gui.error.notFolder", "C:/missing");
        assertTrue(message.contains("C:/missing"));
    }

    @Test
    void getWithArgsUsesLocaleIndependentNumberFormatting() {
        String message = Messages.get("parsing.warn.lowConfidence", "Tiago", 0.6);
        assertTrue(message.contains("0.60"), "expected a dot decimal separator regardless of default locale: " + message);
    }

    @Test
    void missingKeyThrows() {
        assertThrows(java.util.MissingResourceException.class, () -> Messages.get("no.such.key"));
    }
}
