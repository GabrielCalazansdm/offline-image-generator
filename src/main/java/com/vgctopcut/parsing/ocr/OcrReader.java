package com.vgctopcut.parsing.ocr;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Runs Tesseract OCR on a standings screenshot/photo, returning positioned words. */
final class OcrReader {
    private OcrReader() {}

    private static String resolveTessdataPath() {
        String env = System.getenv("TESSDATA_PREFIX");
        if (env != null && new File(env).isDirectory())
            return env;

        // Bundled data shipped next to the jar (e.g. the standalone Windows build).
        File bundled = new File(com.vgctopcut.resources.Utils.resolveAppDir(), "tessdata");
        if (new File(bundled, "eng.traineddata").isFile())
            return bundled.getAbsolutePath();

        String[] candidates = {
            "C:\\Program Files\\Tesseract-OCR\\tessdata",
            "/usr/share/tesseract-ocr/5/tessdata",
            "/usr/share/tesseract-ocr/4.00/tessdata",
            "/usr/share/tessdata",
            "/opt/homebrew/share/tessdata",
        };

        for (String c : candidates) {
            if (new File(c).isDirectory())
                return c;
        }

        return null;
    }

    private static List<OcrWord> ocrPass(BufferedImage image) {
        ITesseract tesseract = new Tesseract();
        String tessdata = resolveTessdataPath();
        if (tessdata != null)
            tesseract.setDatapath(tessdata);

        tesseract.setLanguage("eng");
        List<OcrWord> words = new ArrayList<>();

        try {
            List<net.sourceforge.tess4j.Word> raw = tesseract.getWords(image, net.sourceforge.tess4j.ITessAPI.TessPageIteratorLevel.RIL_WORD);
            for (net.sourceforge.tess4j.Word w : raw) {
                String text = w.getText() == null ? "" : w.getText().strip();
                if (text.isEmpty()) continue;
                Rectangle box = w.getBoundingBox();
                words.add(new OcrWord(text, box.x, box.y));
            }
        } catch (Exception e) {
            throw new RuntimeException("Tesseract OCR failed: " + e.getMessage(), e);
        }
        return words;
    }

    private static BufferedImage upscale(BufferedImage src, int scale) {
        if (scale == 1) return src;
        int w = src.getWidth() * scale, h = src.getHeight() * scale;

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();

        return out;
    }

    static List<OcrWord> ocrWords(File imagePath, int scale) throws IOException {
        BufferedImage im = ImageIO.read(imagePath);
        BufferedImage rgb = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_RGB);
        rgb.createGraphics().drawImage(im, 0, 0, Color.WHITE, null);
        BufferedImage scaled = upscale(rgb, scale);
        return ocrPass(scaled);
    }
}
