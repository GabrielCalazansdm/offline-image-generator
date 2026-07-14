package com.vgctopcut.parsing.ocr;

/**
 * A candidate (name, row) match considered while greedily assigning names to table rows.
 *
 * @param score  fuzzy-match score for this name against this row
 * @param name   the candidate player name
 * @param rowIdx index of the candidate row in the clustered-rows list
 */
public record Pair(double score, String name, int rowIdx) {}
