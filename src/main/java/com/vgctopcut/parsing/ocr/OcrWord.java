package com.vgctopcut.parsing.ocr;

/**
 * A single word Tesseract read off a standings image, with its bounding-box position.
 *
 * @param text the recognized text
 * @param left horizontal position of the word's bounding box
 * @param top  vertical position of the word's bounding box
 */
public record OcrWord(String text, double left, double top) {}
