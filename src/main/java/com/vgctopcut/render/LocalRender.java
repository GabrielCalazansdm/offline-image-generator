package com.vgctopcut.render;

import com.vgctopcut.Constants;
import com.vgctopcut.parsing.pdf.MonSet;
import com.vgctopcut.resources.Resources;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.List;
import java.util.*;

/** Renders the final top-cut standings PNG (bundled template/fonts + per-player rows, icons, and CP) via {@link #renderTopcut}. */
public class LocalRender {
    private static void drawImageAt(Graphics2D g, BufferedImage img, int x, int y) {
        g.drawImage(img, x, y, null);
    }

    private static void drawImageScaled(Graphics2D g, BufferedImage img, int x, int y, int w, int h) {
        g.drawImage(img, x, y, w, h, null);
    }

    /** Scales {@code img} to fit within a {@code boxW}x{@code boxH} box (preserving aspect ratio) and centers it there. */
    private static void drawImageFitted(Graphics2D g, BufferedImage img, int x, int y, int boxW, int boxH) {
        double scale = Math.min(boxW / (double) img.getWidth(), boxH / (double) img.getHeight());
        int w = (int) Math.round(img.getWidth() * scale);
        int h = (int) Math.round(img.getHeight() * scale);
        drawImageScaled(g, img, x + (boxW - w) / 2, y + (boxH - h) / 2, w, h);
    }

    /**
     * PIL anchor="ls": (x,y) is the left edge, baseline. Java's drawString already does this.
     */
    private static void drawTextLeftBaseline(Graphics2D g, String text, int x, int y) {
        g.drawString(text, x, y);
    }

    /**
     * PIL anchor="rs": (x,y) is the right edge, baseline.
     */
    private static void drawTextRightBaseline(Graphics2D g, String text, int x, int y) {
        FontMetrics fm = g.getFontMetrics();
        int width = fm.stringWidth(text);
        g.drawString(text, x - width, y);
    }

    /** Side length (px) the logo and tour-type icon are each drawn/fit into, and the gap (px) after each. */
    private static final int HEADER_BADGE_SIZE = 142;
    private static final int HEADER_BADGE_GAP = 16;

    /**
     * Composes the bundled template, tournament header, division counts, and each ranked player's
     * row (name, record, CP earned, Pokemon/item icons) into a single PNG at {@code outputPath}.
     *
     * @param tourName      tournament name, drawn in the header
     * @param tourType      tournament type code (e.g. "WEEKLY", "REGIONAL"); selects the tour icon and CP table
     * @param date          date string, drawn right-aligned in the header
     * @param tourFormat    format string (e.g. "VGC 2026 - Regulation M-B"), drawn under the tournament name
     * @param divisions     player count per division key ("junior"/"senior"/"master")
     * @param rankedPlayers players in rank order (index 0 = 1st place)
     * @param logoFile      optional logo image drawn before (to the left of) the tournament name; {@code null} to omit
     * @param transparentBackground if true, leaves the canvas alpha 0 instead of filling it with the bundled blue background
     * @param scale         output scale factor (1 = native template resolution, 2 = double, etc.); text and
     *                      vector shapes render crisply at any scale, bitmap icons upscale smoothly (not sharper)
     * @param outputPath    file the rendered PNG is written to
     * @throws IOException if a bundled/cached image, or {@code logoFile}, can't be read, or the output PNG can't be written
     */
    public static void renderTopcut(
            String tourName, String tourType, String date, String tourFormat,
            Map<String, Integer> divisions, List<Player> rankedPlayers, File logoFile,
            boolean transparentBackground, int scale, File outputPath
    ) throws IOException {
        Font fontRegular = Resources.loadFont("Montserrat/static/Montserrat-Regular.ttf", 24);
        Font fontBold = Resources.loadFont("Montserrat/static/Montserrat-Bold.ttf", 24);
        Font fontPlayer = Resources.loadFont("Montserrat/static/Montserrat-Bold.ttf", 18);
        Font numPlayerFont = Resources.loadFont("Edo/edo.ttf", 24);

        BufferedImage template = Resources.loadBundledImage("fulltemplate_v2.png");
        int w = template.getWidth();

        int totalP = rankedPlayers.size() - 1;
        int dynamicHeight = 346 + (40 * (totalP % 2)) + 151 * (totalP / 2) + 50;

        BufferedImage im = new BufferedImage(w * scale, dynamicHeight * scale, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.scale(scale, scale); // every coordinate/size below stays in native (1x) template units

        if (!transparentBackground) {
            BufferedImage background = Resources.loadBundledImage("solid_background.png");
            g.drawImage(background, 0, 0, w, dynamicHeight, 0, 0, w, dynamicHeight, null);
        }

        BufferedImage headerBar = Resources.loadBundledImage("header_bar.png");
        drawImageAt(g, headerBar, 0, 41);

        int headerX = 22;
        if (logoFile != null) {
            BufferedImage logo = ImageIO.read(logoFile);
            if (logo == null) throw new IOException("not a recognizable image: " + logoFile);
            drawImageFitted(g, logo, headerX, 25, HEADER_BADGE_SIZE, HEADER_BADGE_SIZE);
            headerX += HEADER_BADGE_SIZE + HEADER_BADGE_GAP;
        }

        boolean hasIcon = Constants.ICON_TOUR_TYPES.contains(tourType);
        if (hasIcon) {
            BufferedImage tourIcon = Resources.loadBundledImage("tours/" + tourType.toLowerCase() + ".png");
            drawImageAt(g, tourIcon, headerX, 25);
            headerX += HEADER_BADGE_SIZE + HEADER_BADGE_GAP;
        }

        int nameX = (logoFile != null || hasIcon) ? headerX + 20 : 60;
        g.setColor(Color.WHITE);
        g.setFont(fontBold);
        drawTextLeftBaseline(g, tourName, nameX, 80);
        g.setFont(fontRegular);
        drawTextLeftBaseline(g, tourFormat, nameX, 115);

        g.setFont(fontBold);
        drawTextRightBaseline(g, date, 860, 98);

        List<DivisionSlot> divisionSlots = List.of(
                new DivisionSlot("junior", "JR", 940),
                new DivisionSlot("senior", "SR", 1010),
                new DivisionSlot("master", "MA", 1080)
        );
        for (DivisionSlot slot : divisionSlots) {
            int count = divisions.getOrDefault(slot.getKey(), 0);
            if (count > 0) {
                drawTextRightBaseline(g, slot.getLabel(), slot.getX(), 80);
                drawTextRightBaseline(g, String.valueOf(count), slot.getX(), 115);
            }
        }

        int[][] cpDist = Constants.CP_DISTRIBUTION.get(tourType);
        int mult2 = 0;

        BufferedImage playerElTemplate = Resources.loadBundledImage("player_element_circles.png");

        for (int i = 0; i < rankedPlayers.size(); i++) {
            Player player = rankedPlayers.get(i);

            int playerElX = (i % 2 == 0) ? 35 : 573;
            int playerElY = 215 + (40 * (i % 2)) + 151 * (i / 2);
            drawImageAt(g, playerElTemplate, playerElX, playerElY);

            int numPlayerX = (i % 2 == 0) ? 75 : 615;
            int numPlayerY = 250 + (40 * (i % 2)) + 151 * (i / 2);
            g.setFont(numPlayerFont);
            drawTextRightBaseline(g, String.valueOf(i + 1), numPlayerX, numPlayerY);

            if (cpDist != null) {
                int curP = i + 1;
                int[] curSel = cpDist[mult2];
                int curCp = divisions.getOrDefault("master", 0) >= curSel[1] ? curSel[0] : 0;
                if ((curP & (curP - 1)) == 0 && curP != 0) {
                    mult2 = Math.min(mult2 + 1, cpDist.length - 1);
                }
                if (curCp > 0) {
                    g.setFont(fontPlayer);
                    String cpText = curCp + " CP";
                    if (i % 2 == 0) {
                        drawTextRightBaseline(g, cpText, 506, 253 + 150 * (i / 2));
                    } else {
                        drawTextRightBaseline(g, cpText, 1045, 293 + 150 * (i / 2));
                    }
                }
            }

            String playerName = player.getName();
            if (playerName.length() > 23) {
                String[] pNames = playerName.split(" ");
                if (pNames.length > 2) {
                    String[] trimmed = {pNames[0], pNames[pNames.length - 1]};
                    String joined = String.join(" ", trimmed);
                    if (joined.length() <= 23) {
                        playerName = joined;
                    } else {
                        trimmed[1] = trimmed[1].substring(0, 1) + ".";
                        playerName = String.join(" ", trimmed);
                    }
                } else {
                    pNames[pNames.length - 1] = pNames[pNames.length - 1].substring(0, 1) + ".";
                    playerName = String.join(" ", pNames);
                }
            }

            g.setFont(fontPlayer);
            if (i % 2 == 0) {
                drawTextLeftBaseline(g, playerName, 108, 253 + 150 * (i / 2));
                drawTextRightBaseline(g, player.getRecord(), 412, 253 + 150 * (i / 2));
            } else {
                drawTextLeftBaseline(g, playerName, 646, 293 + 150 * (i / 2));
                drawTextRightBaseline(g, player.getRecord(), 950, 293 + 150 * (i / 2));
            }

            int iconPokemonY = 274 + (41 * (i % 2)) + 151 * (i / 2);
            int iconPokemonXBase = (i % 2 == 0) ? 49 : 587;
            int iconItemY = 320 + (40 * (i % 2)) + 150 * (i / 2);
            int iconItemXBase = (i % 2 == 0) ? 94 : 632;

            List<MonSet> monSets = player.getMonSets();
            for (int p = 0; p < monSets.size(); p++) {
                MonSet monSet = monSets.get(p);
                String iconName = MonSet.iconNameFor(monSet);
                File iconPath = Resources.ensurePokemonIcon(iconName);
                if (iconPath != null) {
                    BufferedImage pIcon = Resources.loadCachedImage(iconPath);
                    drawImageScaled(g, pIcon, iconPokemonXBase + 80 * p, iconPokemonY, 60, 60);
                }

                String itemName = monSet.getOrDefault("item", "");
                if (itemName.strip().equalsIgnoreCase("(none)")) {
                    itemName = ""; // the PDF sheet writes this literal placeholder for "no item held"
                }
                if (!itemName.isEmpty()) {
                    File itemPath = Resources.ensureItemIcon(itemName);
                    if (itemPath != null) {
                        int itemSize = 40;
                        int offset = (itemSize - 24) / 2; // keep the badge centered on the same spot as before
                        BufferedImage itemIcon = Resources.loadCachedImage(itemPath);
                        drawImageScaled(g, itemIcon,
                                iconItemXBase + 80 * p - offset, iconItemY - offset, itemSize, itemSize);
                    }
                }
            }
        }

        g.dispose();
        ImageIO.write(im, "PNG", outputPath);
    }
}
