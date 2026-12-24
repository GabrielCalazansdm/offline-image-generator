package com.vgctopcut.parsing.pdf;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One Pokemon's parsed fields: species, nature, ability, item, move1..move4 (any may be absent).
 */
public class MonSet extends LinkedHashMap<String, String> {
    /**
     * @param key      field name, e.g. "species"/"item"/"ability"/"nature"/"move1".."move4"
     * @param fallback value to return if {@code key} is absent
     * @return the field's value, or {@code fallback} if not present
     */
    public String get(String key, String fallback) {
        return getOrDefault(key, fallback);
    }

    /**
     * "Species" or "Species (Species-Mega[-X/-Y])" when holding its Mega Stone.
     *
     * @param monSet the parsed set to describe
     * @return the display name
     */
    public static String speciesDisplayName(MonSet monSet) {
        String species = monSet.getOrDefault("species", "");
        String item = monSet.getOrDefault("item", "");
        String key = item.toLowerCase().strip();
        MegaStone mega = MegaStone.MEGA_STONES.get(key);
        if (mega != null && mega.getBaseSpecies().equalsIgnoreCase(species)) {
            return species + " (" + species + "-Mega" + mega.getSuffix() + ")";
        }
        return species;
    }

    private static final java.util.regex.Pattern PARENTHETICAL_FORM =
        java.util.regex.Pattern.compile("^(.+?)\\s*\\(([^)]+)\\)$");
    private static final Map<String, String> REGIONAL_FORM_ALIASES = Map.of(
        "alolan", "alola",
        "galarian", "galar",
        "hisuian", "hisui",
        "paldean", "paldea"
    );

    /**
     * Some team-list PDFs spell out forms as "Species (Form Description)" (e.g. "Ninetales (Alolan
     * Form)", "Lycanroc (Dusk Form)", "Basculegion (Male)") rather than Showdown's hyphenated
     * "Species-Form" style the sprite index uses, so this untangles the parenthetical into a slug.
     *
     * @param species a species name, with or without a "(Form Description)" suffix
     * @return a best-effort sprite-index-style slug, e.g. "ninetales-alola", "basculegion"
     */
    private static String speciesSlug(String species) {
        java.util.regex.Matcher m = PARENTHETICAL_FORM.matcher(species.strip());
        if (!m.matches()) {
            return species.toLowerCase().replace(" ", "-");
        }

        String baseSlug = m.group(1).toLowerCase().replace(" ", "-");
        String descriptor = m.group(2).strip();
        descriptor = descriptor.replaceAll("(?i)\\s+(form|pattern|type)$", "").strip();
        descriptor = REGIONAL_FORM_ALIASES.getOrDefault(descriptor.toLowerCase(), descriptor);

        if (descriptor.isEmpty() || descriptor.equalsIgnoreCase("male")) {
            return baseSlug;
        }
        return baseSlug + "-" + descriptor.toLowerCase().replace(" ", "-");
    }

    /**
     * Sprite-index key (e.g. "blastoise-mega", "charizard-mega-x") for a set.
     *
     * @param monSet the parsed set to key
     * @return the sprite-index key
     */
    public static String iconNameFor(MonSet monSet) {
        String species = monSet.getOrDefault("species", "");
        String item = monSet.getOrDefault("item", "");
        String key = item.toLowerCase().strip();

        MegaStone mega = MegaStone.MEGA_STONES.get(key);
        if (mega != null && mega.getBaseSpecies().equalsIgnoreCase(species)) {
            String megaSuffix = mega.getSuffix().isEmpty() ? "-mega" : "-mega" + mega.getSuffix().toLowerCase();
            return speciesSlug(species) + megaSuffix;
        }

        return speciesSlug(species);
    }

    /**
     * @param monSet the parsed set to format
     * @param level  level line to include, e.g. "50"
     * @param evs    EV spread line to include (e.g. "252 Atk / 4 SpD / 252 Spe"), or blank/{@code null} to omit it
     * @return the set formatted in Pokemon Showdown's import/export text format
     */
    public static String toShowdown(MonSet monSet, String level, String evs) {
        StringBuilder sb = new StringBuilder();
        String header = speciesDisplayName(monSet);
        if (monSet.get("item") != null && !monSet.get("item").isEmpty()) {
            header += " @ " + monSet.get("item");
        }

        sb.append(header).append('\n');
        if (monSet.get("ability") != null && !monSet.get("ability").isEmpty()) {
            sb.append("Ability: ").append(monSet.get("ability")).append('\n');
        }

        sb.append("Level: ").append(level).append('\n');
        if (evs != null && !evs.isEmpty()) {
            sb.append("EVs: ").append(evs).append('\n');
        }

        if (monSet.get("nature") != null && !monSet.get("nature").isEmpty()) {
            sb.append(monSet.get("nature")).append(" Nature\n");
        }
        for (String moveKey : new String[]{"move1", "move2", "move3", "move4"}) {
            String move = monSet.get(moveKey);
            if (move != null && !move.isEmpty()) {
                sb.append("- ").append(move).append('\n');
            }
        }

        return sb.toString().stripTrailing();
    }
}
