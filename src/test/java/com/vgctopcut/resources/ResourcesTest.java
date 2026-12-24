package com.vgctopcut.resources;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class ResourcesTest {

    @Test
    void resolvePokemonIconKeyReturnsExactMatchDirectly() {
        assertEquals("ninetales-alola", Resources.resolvePokemonIconKey("ninetales-alola"));
    }

    @Test
    void resolvePokemonIconKeyFallsBackToBaseSpeciesWhenFormHasNoOwnSprite() {
        assertEquals("sinistcha", Resources.resolvePokemonIconKey("sinistcha-unremarkable"));
        assertEquals("vivillon", Resources.resolvePokemonIconKey("vivillon-meadow"));
    }

    @Test
    void resolvePokemonIconKeyReturnsNullWhenNothingMatches() {
        assertNull(Resources.resolvePokemonIconKey("not-a-real-pokemon"));
    }
}
