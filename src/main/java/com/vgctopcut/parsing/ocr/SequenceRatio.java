package com.vgctopcut.parsing.ocr;

/**
 * A faithful-enough port of Python's difflib.SequenceMatcher(None, a, b).ratio()
 * (the Ratcliff/Obershelp algorithm: recursively find the longest matching
 * substring, then recurse on the unmatched prefix/suffix on each side) for
 * the short, junk-free, alphanumeric tokens this project compares.
 */
final class SequenceRatio {
    private SequenceRatio() {
    }

    public static double ratio(String a, String b) {
        if (a.isEmpty() && b.isEmpty())
            return 1.0;

        int total = a.length() + b.length();

        return 2.0 * matches(a, b) / total;
    }

    private static int matches(String a, String b) {
        if (a.isEmpty() || b.isEmpty())
            return 0;

        int[] m = longestMatch(a, b);
        int aStart = m[0];
        int bStart = m[1];
        int size = m[2];

        if (size == 0)
            return 0;

        int total = size;
        total += matches(a.substring(0, aStart), b.substring(0, bStart));
        total += matches(a.substring(aStart + size), b.substring(bStart + size));

        return total;
    }

    /**
     * Returns {aStart, bStart, size} of the longest common contiguous substring.
     */
    private static int[] longestMatch(String a, String b) {
        int bestI = 0;
        int bestJ = 0;
        int bestSize = 0;

        int k;
        int la = a.length();
        int lb = b.length();

        for (int i = 0; i < la; i++) {
            if (la - i <= bestSize)
                break;

            for (int j = 0; j < lb; j++) {
                if (lb - j <= bestSize)
                    break;

                int maxK = Math.min(la - i, lb - j);

                for (k = 0; k < maxK && a.charAt(i + k) == b.charAt(j + k); k++) {
                    continue;
                }

                if (k > bestSize) {
                    bestI = i;
                    bestJ = j;
                    bestSize = k;
                }
            }
        }
        return new int[]{bestI, bestJ, bestSize};
    }
}
