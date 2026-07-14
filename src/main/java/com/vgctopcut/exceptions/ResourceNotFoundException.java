package com.vgctopcut.exceptions;

import java.io.IOException;

/** Thrown when a bundled resource (font, image, data file) cannot be found or loaded from the classpath. */
public class ResourceNotFoundException extends RuntimeException {
    /** @param message description of which resource was missing and why */
    public ResourceNotFoundException(String message) {
        super(message);
    }

    /**
     * @param message description of which resource was missing and why
     * @param e       the underlying I/O failure
     */
    public ResourceNotFoundException(String message, IOException e) {
        super(message,e);
    }
}
