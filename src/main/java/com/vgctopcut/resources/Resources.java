package com.vgctopcut.resources;

import com.vgctopcut.Constants;
import com.vgctopcut.exceptions.ResourceNotFoundException;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads bundled resources (fonts, images, the Pokemon/item name-to-sprite-id indexes) from the
 * classpath, and downloads/caches Pokemon and item sprites from remote sources on demand.
 */
public class Resources {
    private enum FetchOutcome {CACHED, DOWNLOADED, FAILED}

    /** Pokemon display name to sprite id, loaded from the bundled {@code pokemon_clean.txt}. */
    public static final Map<String, String> POKEMON_INDEX = loadIndex("pokemon_clean.txt", false);
    /** Item display name to (zero-padded) sprite id, loaded from the bundled {@code items_clean.txt}. */
    public static final Map<String, String> ITEM_INDEX = loadIndex("items_clean.txt", true);

    private static InputStream openResource(String resourcePath) {
        InputStream in = Resources.class.getClassLoader().getResourceAsStream(resourcePath);
        if (in == null) {
            throw new ResourceNotFoundException(Messages.get("resources.error.resourceNotFound", resourcePath));
        }
        return in;
    }

    private static Map<String, String> loadIndex(String resourceName, boolean padId) {
        Map<String, String> index = new HashMap<>();
        try (InputStream is = openResource(resourceName)) {
            try (InputStreamReader isr = new InputStreamReader(is, StandardCharsets.UTF_8)) {

                try (BufferedReader r = new BufferedReader(isr)) {
                    for (String line = r.readLine(); line != null; line = r.readLine()) {
                        line = line.strip();
                        if (line.isEmpty())
                            continue;

                        String[] parts = line.split("\\|", 2);
                        if (parts.length != 2)
                            continue;

                        String value = parts[1];
                        if (padId)
                            value = "0".repeat(Math.max(0, 4 - value.length())) + value;

                        index.put(parts[0], value);
                    }
                }
            }
        } catch (IOException e) {
            throw new ResourceNotFoundException(Messages.get("resources.error.bundledResourceLoad", resourceName), e);
        }

        return index;
    }

    /**
     * @param imgRelativePath path under the bundled {@code img/} classpath folder, e.g. "header_bar.png"
     * @return the decoded image
     * @throws RuntimeException if the resource is missing or not a decodable image
     */
    public static BufferedImage loadBundledImage(String imgRelativePath) {
        try (InputStream in = openResource("img/" + imgRelativePath)) {
            BufferedImage img = ImageIO.read(in);
            if (img == null) throw new IOException("not a recognizable image");
            return img;
        } catch (IOException e) {
            throw new RuntimeException(Messages.get("resources.error.bundledImageLoad", imgRelativePath), e);
        }
    }

    /**
     * Loads a sprite from the on-disk cache (downloaded Pokemon/item icons — not bundled in the jar).
     *
     * @param file cached sprite file, e.g. from {@link #ensurePokemonIcon} or {@link #ensureItemIcon}
     * @return the decoded image
     * @throws RuntimeException if the file can't be read or isn't a decodable image
     */
    public static BufferedImage loadCachedImage(File file) {
        try {
            BufferedImage img = ImageIO.read(file);
            if (img == null) throw new IOException("not a recognizable image");
            return img;
        } catch (IOException e) {
            throw new RuntimeException(Messages.get("resources.error.cachedSpriteLoad", file), e);
        }
    }

    /**
     * @param fontsRelativePath path under the bundled {@code fonts/} classpath folder, e.g. "Edo/edo.ttf"
     * @param size              point size to derive the returned font at
     * @return the loaded font, at {@code size}
     * @throws RuntimeException if the resource is missing or not a valid TrueType font
     */
    public static Font loadFont(String fontsRelativePath, float size) {
        try (InputStream in = Resources.openResource("fonts/" + fontsRelativePath)) {
            Font base = Font.createFont(Font.TRUETYPE_FONT, in);
            return base.deriveFont(size);
        } catch (Exception e) {
            throw new RuntimeException(Messages.get("resources.error.bundledFontLoad", fontsRelativePath), e);
        }
    }

    private static String slugifyItem(String itemName) {
        String slug = itemName.toLowerCase().replace("'", "");
        slug = slug.replaceAll("[^a-z0-9]+", "-");
        slug = slug.replaceAll("^-+|-+$", "");
        return slug;
    }

    /** Serebii's item sprite filenames drop all spaces/punctuation rather than hyphenating, e.g. "fairyfeather". */
    private static String slugifyItemSerebii(String itemName) {
        return itemName.toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    private static void download(String url, File dest, boolean withUserAgent) throws IOException {
        java.net.URL u = java.net.URI.create(url).toURL();
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) u.openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("User-Agent", withUserAgent ? "Mozilla/5.0" : "vgc-topcut-image-generator");
        conn.setInstanceFollowRedirects(true);
        int status = conn.getResponseCode();
        if (status != 200) {
            throw new IOException("HTTP " + status);
        }
        try (InputStream in = conn.getInputStream()) {
            Files.copy(in, dest.toPath());
        } finally {
            conn.disconnect();
        }
    }

    private static String toShowdownPokemonSlug(String iconName) {
        return iconName.replace("-mega-x", "-megax").replace("-mega-y", "-megay");
    }

    private static List<String> pokemonCandidateUrls(String iconId, String iconName) {
        return List.of(
                Constants.POKEMON_ICONS_SRC + iconId + ".png",
                Constants.SHOWDOWN_POKEMON_SRC + toShowdownPokemonSlug(iconName) + ".png"
        );
    }

    private static List<String> itemCandidateUrls(String itemName) {
        String slug = slugifyItem(itemName);
        return List.of(
                Constants.ITEM_SPRITE_SRC + slug + ".png",
                Constants.SHOWDOWN_ITEM_SRC + slug + ".png",
                Constants.SEREBII_ITEM_SRC + slugifyItemSerebii(itemName) + ".png"
        );
    }

    private static boolean downloadFirstSuccess(List<String> candidateUrls, File dest, boolean withUserAgent) {
        for (String url : candidateUrls) {
            try {
                download(url, dest, withUserAgent);
                return true;
            } catch (Exception ignored) {

            }
        }
        return false;
    }

    /**
     * Returns the local cached sprite for {@code iconName}, downloading it first if not already cached.
     *
     * @param iconName sprite-index key (e.g. "blastoise-mega"), see {@link com.vgctopcut.parsing.pdf.MonSet#iconNameFor}
     * @return the local cache file, or {@code null} if the icon has no known sprite id or couldn't be downloaded
     *         (logged as a warning rather than thrown, so a missing sprite doesn't fail the whole render)
     */
    public static File ensurePokemonIcon(String iconName) {
        String resolvedName = resolvePokemonIconKey(iconName);
        if (resolvedName == null) {
            System.out.println(Messages.get("resources.warn.noPokemonEntry",
                    iconName, new File(Constants.LOCAL_POKEMON_ICONS_DIR, "<id>.png")));
            return null;
        }
        String iconId = POKEMON_INDEX.get(resolvedName);
        File localPath = new File(Constants.LOCAL_POKEMON_ICONS_DIR, iconId + ".png");
        if (localPath.isFile())
            return localPath;

        Constants.LOCAL_POKEMON_ICONS_DIR.mkdirs();
        List<String> candidates = pokemonCandidateUrls(iconId, resolvedName);
        if (downloadFirstSuccess(candidates, localPath, false))
            return localPath;
        System.out.println(Messages.get("resources.warn.pokemonDownloadFailed", iconName, candidates, localPath));
        return null;
    }

    /**
     * Some form descriptors (e.g. "sinistcha-unremarkable", "vivillon-meadow") don't have their own
     * sprite entry — the index only has the base species, since the sprite doesn't actually vary by
     * that particular form/pattern. So if the exact key isn't indexed, this falls back to
     * progressively shorter prefixes (dropping one hyphenated segment at a time) until one matches.
     *
     * @param iconName sprite-index key, e.g. "vivillon-meadow"
     * @return the indexed key that resolves it (possibly {@code iconName} itself), or {@code null} if none match
     */
    static String resolvePokemonIconKey(String iconName) {
        String candidate = iconName;
        while (candidate != null) {
            if (POKEMON_INDEX.containsKey(candidate)) return candidate;
            int lastDash = candidate.lastIndexOf('-');
            if (lastDash < 0) return null;
            candidate = candidate.substring(0, lastDash);
        }
        return null;
    }

    /**
     * Downloads and caches every known Pokemon and item sprite up front (skipping any already cached),
     * logging progress and a final cached/downloaded/unavailable tally for each category.
     */
    public static void prefetchAllSprites() {
        Constants.LOCAL_POKEMON_ICONS_DIR.mkdirs();
        Constants.LOCAL_ITEMS_DIR.mkdirs();

        System.out.println(Messages.get("resources.log.prefetchingPokemon", POKEMON_INDEX.size(), Constants.LOCAL_POKEMON_ICONS_DIR));
        int[] pokemonTally = new int[3]; // cached, downloaded, failed
        int i = 0;
        List<String> pokemonNames = new ArrayList<>(POKEMON_INDEX.keySet());
        Collections.sort(pokemonNames);
        for (String name : pokemonNames) {
            i++;
            String iconId = POKEMON_INDEX.get(name);
            File localPath = new File(Constants.LOCAL_POKEMON_ICONS_DIR, iconId + ".png");
            FetchOutcome outcome = fetch(localPath, pokemonCandidateUrls(iconId, name), false);
            pokemonTally[outcome.ordinal()]++;
            if (outcome == FetchOutcome.FAILED) System.out.println(Messages.get("resources.log.missing", name));
            if (i % 200 == 0 || i == pokemonNames.size()) {
                System.out.println(Messages.get("resources.log.progress", i, pokemonNames.size()));
            }
        }
        System.out.println(Messages.get("resources.log.pokemonSummary",
                pokemonTally[FetchOutcome.CACHED.ordinal()], pokemonTally[FetchOutcome.DOWNLOADED.ordinal()], pokemonTally[FetchOutcome.FAILED.ordinal()]));

        System.out.println(Messages.get("resources.log.prefetchingItems", ITEM_INDEX.size(), Constants.LOCAL_ITEMS_DIR));
        int[] itemTally = new int[3];
        i = 0;
        List<String> itemNames = new ArrayList<>();
        for (String name : ITEM_INDEX.keySet()) if (!name.equals("None")) itemNames.add(name);
        Collections.sort(itemNames);
        for (String name : itemNames) {
            i++;
            String iconId = ITEM_INDEX.get(name);
            File localPath = new File(Constants.LOCAL_ITEMS_DIR, "item_" + iconId + ".png");
            FetchOutcome outcome = fetch(localPath, itemCandidateUrls(name), true);
            itemTally[outcome.ordinal()]++;
            if (outcome == FetchOutcome.FAILED) System.out.println(Messages.get("resources.log.missing", name));
            if (i % 200 == 0 || i == itemNames.size()) {
                System.out.println(Messages.get("resources.log.progress", i, itemNames.size()));
            }
        }
        System.out.println(Messages.get("resources.log.itemSummary",
                itemTally[FetchOutcome.CACHED.ordinal()], itemTally[FetchOutcome.DOWNLOADED.ordinal()], itemTally[FetchOutcome.FAILED.ordinal()]));
    }

    private static FetchOutcome fetch(File localPath, List<String> candidateUrls, boolean withUserAgent) {
        if (localPath.isFile()) return FetchOutcome.CACHED;
        return downloadFirstSuccess(candidateUrls, localPath, withUserAgent) ? FetchOutcome.DOWNLOADED : FetchOutcome.FAILED;
    }

    /**
     * Returns the local cached sprite for {@code itemName}, downloading it first if not already cached.
     *
     * @param itemName held-item display name, e.g. "Life Orb"
     * @return the local cache file, or {@code null} if the item has no known sprite id or couldn't be downloaded
     *         (logged as a warning rather than thrown, so a missing sprite doesn't fail the whole render)
     */
    public static File ensureItemIcon(String itemName) {
        String iconId = ITEM_INDEX.get(itemName);
        if (iconId == null) {
            System.out.println(Messages.get("resources.warn.noItemEntry",
                    itemName, new File(Constants.LOCAL_ITEMS_DIR, "item_<id>.png")));
            return null;
        }
        File localPath = new File(Constants.LOCAL_ITEMS_DIR, "item_" + iconId + ".png");
        if (localPath.isFile()) return localPath;
        Constants.LOCAL_ITEMS_DIR.mkdirs();
        List<String> candidates = itemCandidateUrls(itemName);
        if (downloadFirstSuccess(candidates, localPath, true)) return localPath;
        System.out.println(Messages.get("resources.warn.itemDownloadFailed", itemName, candidates, localPath));
        return null;
    }
}
