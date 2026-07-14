package com.vgctopcut.parsing;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TokenTest {

    @Test
    void addNormalizesEachToken() {
        Token token = new Token();
        token.add("José");
        token.add("Antônio");
        assertEquals(List.of("jose", "antonio"), token);
    }

    @Test
    void addAllNormalizesEveryToken() {
        Token token = new Token();
        token.addAll(Arrays.asList("Thiago", "Pilôtto"));
        assertEquals(List.of("thiago", "pilotto"), token);
    }

    @Test
    void addAllAtIndexNormalizesEveryToken() {
        Token token = new Token();
        token.add("middle");
        token.addAll(0, Arrays.asList("Thiago", "Pilôtto"));
        assertEquals(List.of("thiago", "pilotto", "middle"), token);
    }

    @Test
    void setNormalizesReplacementToken() {
        Token token = new Token();
        token.add("plain");
        token.set(0, "Àccented");
        assertEquals("accented", token.get(0));
    }

    @Test
    void behavesAsAPlainListOfStrings() {
        Token token = new Token();
        assertTrue(token.isEmpty());
        token.add("One");
        token.add("Two");
        assertEquals(2, token.size());
        assertTrue(token.contains("one"));
        assertTrue(token.contains("two"));
    }
}
