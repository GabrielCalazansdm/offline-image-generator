package com.vgctopcut.parsing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TextNormalizerTest {

    @Test
    void stripsAccentsLowercasesAndDropsPunctuation() {
        assertEquals("joseantonio", TextNormalizer.norm("José Antônio"));
        assertEquals("yurifalcao", TextNormalizer.norm("Yuri Falcão"));
        assertEquals("gabrielcalazans", TextNormalizer.norm("Gabriel Calazans"));
    }

    @Test
    void keepsDigits() {
        assertEquals("abc123", TextNormalizer.norm("abc 123"));
    }

    @Test
    void emptyStringStaysEmpty() {
        assertEquals("", TextNormalizer.norm(""));
    }

    @Test
    void whitespaceOnlyStringNormalizesToEmpty() {
        assertEquals("", TextNormalizer.norm("   "));
    }
}
