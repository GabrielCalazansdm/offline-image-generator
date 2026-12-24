package com.vgctopcut.parsing.pdf;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MonSetTest {

    @Test
    void speciesDisplayNameWithoutMegaStoneIsJustTheSpecies() {
        MonSet monSet = new MonSet();
        monSet.put("species", "Garchomp");
        monSet.put("item", "Life Orb");
        assertEquals("Garchomp", MonSet.speciesDisplayName(monSet));
    }

    @Test
    void speciesDisplayNameWithMegaStoneAddsMegaSuffix() {
        MonSet monSet = new MonSet();
        monSet.put("species", "Garchomp");
        monSet.put("item", "Garchompite");
        assertEquals("Garchomp (Garchomp-Mega)", MonSet.speciesDisplayName(monSet));
    }

    @Test
    void speciesDisplayNameWithMegaXYSuffix() {
        MonSet monSet = new MonSet();
        monSet.put("species", "Charizard");
        monSet.put("item", "Charizardite X");
        assertEquals("Charizard (Charizard-Mega-X)", MonSet.speciesDisplayName(monSet));
    }

    @Test
    void iconNameForWithoutMegaStoneIsLowercasedSpecies() {
        MonSet monSet = new MonSet();
        monSet.put("species", "Iron Bundle");
        assertEquals("iron-bundle", MonSet.iconNameFor(monSet));
    }

    @Test
    void iconNameForWithMegaStoneAddsMegaSuffix() {
        MonSet monSet = new MonSet();
        monSet.put("species", "Charizard");
        monSet.put("item", "Charizardite Y");
        assertEquals("charizard-mega-y", MonSet.iconNameFor(monSet));
    }

    @Test
    void iconNameForIgnoresMegaStoneHeldByAnUnrelatedSpecies() {
        MonSet monSet = new MonSet();
        monSet.put("species", "Pikachu");
        monSet.put("item", "Garchompite");
        assertEquals("pikachu", MonSet.iconNameFor(monSet));
    }

    @Test
    void iconNameForTranslatesRegionalFormParenthetical() {
        MonSet monSet = new MonSet();
        monSet.put("species", "Ninetales (Alolan Form)");
        assertEquals("ninetales-alola", MonSet.iconNameFor(monSet));
    }

    @Test
    void iconNameForKeepsNonRegionalFormDescriptorAsSuffix() {
        MonSet monSet = new MonSet();
        monSet.put("species", "Lycanroc (Dusk Form)");
        assertEquals("lycanroc-dusk", MonSet.iconNameFor(monSet));
    }

    @Test
    void iconNameForDropsMaleQualifierAsTheDefaultForm() {
        MonSet monSet = new MonSet();
        monSet.put("species", "Basculegion (Male)");
        assertEquals("basculegion", MonSet.iconNameFor(monSet));
    }

    @Test
    void toShowdownFormatsFullSet() {
        MonSet monSet = new MonSet();
        monSet.put("species", "Garchomp");
        monSet.put("item", "Life Orb");
        monSet.put("ability", "Rough Skin");
        monSet.put("nature", "Jolly");
        monSet.put("move1", "Earthquake");
        monSet.put("move2", "Dragon Claw");

        String expected = String.join("\n",
            "Garchomp @ Life Orb",
            "Ability: Rough Skin",
            "Level: 50",
            "EVs: 252 Atk / 4 SpD / 252 Spe",
            "Jolly Nature",
            "- Earthquake",
            "- Dragon Claw"
        );
        assertEquals(expected, MonSet.toShowdown(monSet, "50", "252 Atk / 4 SpD / 252 Spe"));
    }

    @Test
    void toShowdownOmitsBlankOptionalFields() {
        MonSet monSet = new MonSet();
        monSet.put("species", "Pikachu");

        String expected = String.join("\n", "Pikachu", "Level: 50");
        assertEquals(expected, MonSet.toShowdown(monSet, "50", ""));
    }
}
