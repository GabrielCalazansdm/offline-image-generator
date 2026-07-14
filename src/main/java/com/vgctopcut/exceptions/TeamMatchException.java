package com.vgctopcut.exceptions;

/** Thrown when a standings display name cannot be matched to exactly one PDF team file. */
public class TeamMatchException extends RuntimeException {
    /** @param message description of why the match failed (no candidates, or multiple ambiguous candidates) */
    public TeamMatchException(String message) {
        super(message);
    }
}

