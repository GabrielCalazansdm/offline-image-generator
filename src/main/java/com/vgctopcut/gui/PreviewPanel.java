package com.vgctopcut.gui;

import com.vgctopcut.resources.Messages;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Shows the last rendered image scaled to fit the available space (re-scaling as the panel is resized),
 * over a checkerboard so a transparent background stays visible. Double-click opens the full-size file.
 */
public class PreviewPanel extends JComponent {
    private static final int PADDING = 16;
    private static final int CHECKER = 10;

    private BufferedImage image;
    private File file;

    public PreviewPanel() {
        setPreferredSize(new Dimension(480, 400));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && file != null && file.isFile()) {
                    try {
                        Desktop.getDesktop().open(file);
                    } catch (Exception ignored) {
                        // Opening the file is a convenience; failing silently is fine.
                    }
                }
            }
        });
    }

    /** Displays {@code image}, which was read from {@code source}. */
    public void setImage(BufferedImage image, File source) {
        this.image = image;
        this.file = source;
        setToolTipText(image == null ? null : Messages.get("gui.preview.hint"));
        setCursor(image == null ? Cursor.getDefaultCursor() : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int availW = getWidth() - 2 * PADDING;
            int availH = getHeight() - 2 * PADDING;

            if (image == null || availW <= 0 || availH <= 0) {
                paintPlaceholder(g);
                return;
            }

            double scale = Math.min(1.0, Math.min(availW / (double) image.getWidth(), availH / (double) image.getHeight()));
            int w = (int) Math.round(image.getWidth() * scale);
            int h = (int) Math.round(image.getHeight() * scale);
            int x = (getWidth() - w) / 2;
            int y = (getHeight() - h) / 2;

            paintCheckerboard(g, x, y, w, h);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(image, x, y, w, h, null);
            g.setColor(UIManager.getColor("Component.borderColor"));
            g.drawRect(x - 1, y - 1, w + 1, h + 1);
        } finally {
            g.dispose();
        }
    }

    private void paintCheckerboard(Graphics2D g, int x, int y, int w, int h) {
        Shape oldClip = g.getClip();
        g.clipRect(x, y, w, h);
        Color light = new Color(0xEEEEEE), dark = new Color(0xCCCCCC);
        for (int row = 0; row * CHECKER < h; row++) {
            for (int col = 0; col * CHECKER < w; col++) {
                g.setColor(((row + col) & 1) == 0 ? light : dark);
                g.fillRect(x + col * CHECKER, y + row * CHECKER, CHECKER, CHECKER);
            }
        }
        g.setClip(oldClip);
    }

    private void paintPlaceholder(Graphics2D g) {
        int boxW = Math.max(0, getWidth() - 2 * PADDING), boxH = Math.max(0, getHeight() - 2 * PADDING);
        g.setColor(UIManager.getColor("Component.borderColor"));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6f, 6f}, 0f));
        g.drawRoundRect(PADDING, PADDING, boxW, boxH, 16, 16);

        String text = Messages.get("gui.preview.placeholder");
        g.setColor(UIManager.getColor("Label.disabledForeground"));
        g.setFont(getFont() != null ? getFont() : UIManager.getFont("Label.font"));
        FontMetrics fm = g.getFontMetrics();
        int tx = (getWidth() - fm.stringWidth(text)) / 2;
        int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
        g.drawString(text, Math.max(PADDING + 8, tx), ty);
    }
}
