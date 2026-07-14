package com.vgctopcut.parsing.pdf;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Official Mega Stone -> base species mapping, so sets holding a Mega Stone
 * are identified as "Species-Mega"/"Species-Mega-X"/"Species-Mega-Y" for
 * sprite lookup and displayed as "Species (Species-Mega)" in Showdown text.
 */
public final class MegaStone {
    private final String baseSpecies;
    private final String suffix;

    /** All known Mega Stones, keyed by lowercase item name (e.g. "charizardite x"). */
    public static final Map<String, MegaStone> MEGA_STONES = new LinkedHashMap<>();

    private MegaStone(String baseSpecies, String suffix) {
        this.baseSpecies = baseSpecies;
        this.suffix = suffix;
    }

    /** @return the species this stone Mega Evolves, e.g. "Charizard" */
    public String getBaseSpecies() {
        return baseSpecies;
    }

    /** @return the Mega form suffix, e.g. "" (no branch), "-X", or "-Y" */
    public String getSuffix() {
        return suffix;
    }

    static {
        MEGA_STONES.put("abomasite", new MegaStone("Abomasnow", ""));
        MEGA_STONES.put("absolite", new MegaStone("Absol", ""));
        MEGA_STONES.put("aerodactylite", new MegaStone("Aerodactyl", ""));
        MEGA_STONES.put("aggronite", new MegaStone("Aggron", ""));
        MEGA_STONES.put("alakazite", new MegaStone("Alakazam", ""));
        MEGA_STONES.put("altarianite", new MegaStone("Altaria", ""));
        MEGA_STONES.put("ampharosite", new MegaStone("Ampharos", ""));
        MEGA_STONES.put("audinite", new MegaStone("Audino", ""));
        MEGA_STONES.put("banettite", new MegaStone("Banette", ""));
        MEGA_STONES.put("beedrillite", new MegaStone("Beedrill", ""));
        MEGA_STONES.put("blastoisinite", new MegaStone("Blastoise", ""));
        MEGA_STONES.put("blazikenite", new MegaStone("Blaziken", ""));
        MEGA_STONES.put("cameruptite", new MegaStone("Camerupt", ""));
        MEGA_STONES.put("charizardite x", new MegaStone("Charizard", "-X"));
        MEGA_STONES.put("charizardite y", new MegaStone("Charizard", "-Y"));
        MEGA_STONES.put("diancite", new MegaStone("Diancie", ""));
        MEGA_STONES.put("galladite", new MegaStone("Gallade", ""));
        MEGA_STONES.put("garchompite", new MegaStone("Garchomp", ""));
        MEGA_STONES.put("gardevoirite", new MegaStone("Gardevoir", ""));
        MEGA_STONES.put("gengarite", new MegaStone("Gengar", ""));
        MEGA_STONES.put("glalitite", new MegaStone("Glalie", ""));
        MEGA_STONES.put("gyaradosite", new MegaStone("Gyarados", ""));
        MEGA_STONES.put("heracronite", new MegaStone("Heracross", ""));
        MEGA_STONES.put("houndoominite", new MegaStone("Houndoom", ""));
        MEGA_STONES.put("kangaskhanite", new MegaStone("Kangaskhan", ""));
        MEGA_STONES.put("latiasite", new MegaStone("Latias", ""));
        MEGA_STONES.put("latiosite", new MegaStone("Latios", ""));
        MEGA_STONES.put("lopunnite", new MegaStone("Lopunny", ""));
        MEGA_STONES.put("lucarionite", new MegaStone("Lucario", ""));
        MEGA_STONES.put("manectite", new MegaStone("Manectric", ""));
        MEGA_STONES.put("mawilite", new MegaStone("Mawile", ""));
        MEGA_STONES.put("medichamite", new MegaStone("Medicham", ""));
        MEGA_STONES.put("metagrossite", new MegaStone("Metagross", ""));
        MEGA_STONES.put("mewtwonite x", new MegaStone("Mewtwo", "-X"));
        MEGA_STONES.put("mewtwonite y", new MegaStone("Mewtwo", "-Y"));
        MEGA_STONES.put("pidgeotite", new MegaStone("Pidgeot", ""));
        MEGA_STONES.put("pinsirite", new MegaStone("Pinsir", ""));
        MEGA_STONES.put("sablenite", new MegaStone("Sableye", ""));
        MEGA_STONES.put("salamencite", new MegaStone("Salamence", ""));
        MEGA_STONES.put("sceptilite", new MegaStone("Sceptile", ""));
        MEGA_STONES.put("scizorite", new MegaStone("Scizor", ""));
        MEGA_STONES.put("sharpedonite", new MegaStone("Sharpedo", ""));
        MEGA_STONES.put("slowbronite", new MegaStone("Slowbro", ""));
        MEGA_STONES.put("steelixite", new MegaStone("Steelix", ""));
        MEGA_STONES.put("swampertite", new MegaStone("Swampert", ""));
        MEGA_STONES.put("tyranitarite", new MegaStone("Tyranitar", ""));
        MEGA_STONES.put("venusaurite", new MegaStone("Venusaur", ""));
    }
}
