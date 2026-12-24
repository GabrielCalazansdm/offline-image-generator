package com.vgctopcut;

import com.vgctopcut.resources.Utils;

import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** App-wide technical constants: local cache directories, remote sprite sources, championship-point tables, and tour-type codes. */
public class Constants {
    /** Directory the running jar/classes live in, used as the base for local caches. */
    public static final File APP_DIR = Utils.resolveAppDir();
    /** Local on-disk cache directory for downloaded Pokemon sprites. */
    public static final File LOCAL_POKEMON_ICONS_DIR = new File(APP_DIR, "img/pokemon/projectpokemon");
    /** Local on-disk cache directory for downloaded item sprites. */
    public static final File LOCAL_ITEMS_DIR = new File(APP_DIR, "img/items");

    /** Primary remote source for Pokemon sprite images. */
    public static final String POKEMON_ICONS_SRC = "https://projectpokemon.org/images/sprites-models/sv-sprites-home/";
    /** Primary remote source for item sprite images. */
    public static final String ITEM_SPRITE_SRC = "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/items/";
    /** Fallback (Pokemon Showdown) remote source for Pokemon sprite images. */
    public static final String SHOWDOWN_POKEMON_SRC = "https://play.pokemonshowdown.com/sprites/gen5/";
    /** Fallback (Pokemon Showdown) remote source for item sprite images. */
    public static final String SHOWDOWN_ITEM_SRC = "https://play.pokemonshowdown.com/sprites/itemicons/";
    /** Last-resort (Serebii) remote source for item sprite images — notably covers homebrew/custom Mega Stones the other sources lack. */
    public static final String SEREBII_ITEM_SRC = "https://www.serebii.net/itemdex/sprites/za/";
    /** Championship Points award table keyed by tournament type, each entry an array of {points, minPlayersThreshold} pairs. */
    public static final Map<String, int[][]> CP_DISTRIBUTION = buildCpDistribution();

    /** Tournament type codes that have a bundled tour-icon image. */
    public static final Set<String> ICON_TOUR_TYPES = Set.of(
            "PREMIER", "MSS", "REGIONAL", "INTERNATIONAL", "CUP", "CHALLENGE",
            "OLDREGIONAL", "OLDINTERNATIONAL", "PREMIERBALL", "MASTERBALL",
            "GREATBALL", "ULTRABALL"
    );

    private static Map<String, int[][]> buildCpDistribution() {
        Map<String, int[][]> cp = new HashMap<>();
        cp.put("PREMIER", new int[][]{{30, 0}, {16, 0}, {12, 0}, {8, 17}, {6, 48}, {4, 80}});
        cp.put("MSS", new int[][]{{50, 0}, {40, 0}, {32, 0}, {25, 17}, {20, 48}, {16, 80}, {13, 128}});
        cp.put("OLDREGIONAL", new int[][]{{200, 0}, {160, 0}, {130, 0}, {100, 0}, {80, 48}, {60, 80}, {50, 128}, {40, 256}, {30, 512}, {20, 1024}});
        cp.put("OLDINTERNATIONAL", new int[][]{{500, 0}, {400, 0}, {320, 0}, {250, 0}, {200, 48}, {160, 80}, {130, 128}, {100, 256}, {80, 512}, {60, 1024}, {50, 2046}});
        cp.put("CUP", new int[][]{{50, 0}, {40, 4}, {32, 8}, {25, 17}, {20, 48}, {16, 80}, {13, 128}});
        cp.put("CHALLENGE", new int[][]{{15, 0}, {12, 4}, {10, 8}, {8, 17}, {6, 48}, {4, 80}});
        cp.put("REGIONAL", new int[][]{{350, 0}, {325, 4}, {300, 8}, {280, 17}, {160, 33}, {125, 65}, {100, 129}, {80, 257}, {60, 513}, {40, 1025}, {20, 2049}});
        cp.put("INTERNATIONAL", new int[][]{{750, 0}, {700, 4}, {650, 8}, {600, 17}, {400, 33}, {350, 65}, {250, 129}, {150, 257}, {120, 513}, {80, 1025}, {40, 2049}});
        return cp;
    }
}
