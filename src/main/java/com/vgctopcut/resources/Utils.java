package com.vgctopcut.resources;

import java.io.File;

/** Small filesystem-location utility used by {@link com.vgctopcut.Constants} to anchor local cache directories. */
public class Utils {

    /** @return the directory containing the running jar/classes, or the current working directory as a fallback */
    public static File resolveAppDir() {
        try {
            File location = new File(Utils.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return location.isFile() ? location.getParentFile() : new File(".").getAbsoluteFile();
        } catch (Exception e) {
            return new File(".").getAbsoluteFile();
        }
    }
}
