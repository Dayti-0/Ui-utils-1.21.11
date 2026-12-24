package com.ui_utils.util;

/**
 * Compares mod versions such as "2.4.1" and release tags such as "v2.4.1".
 */
public final class Versions {
    private Versions() {
    }

    /**
     * @return True if the release tag is more recent than the installed version.
     *         False when one of them is missing or is not a version number.
     */
    public static boolean isNewer(String latest, String current) {
        int[] a = parse(latest);
        int[] b = parse(current);
        if (a == null || b == null) return false;

        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int left = i < a.length ? a[i] : 0;
            int right = i < b.length ? b[i] : 0;
            if (left != right) return left > right;
        }
        return false;
    }

    private static int[] parse(String version) {
        if (version == null) return null;
        // "v2.4.1-mc1.21.7" and "2.4.1+build.3" both start with 2.4.1
        String numbers = version.trim().replaceFirst("^[vV]", "").split("[-+ ]", 2)[0];
        String[] parts = numbers.split("\\.");
        int[] result = new int[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) {
                result[i] = Integer.parseInt(parts[i]);
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return result.length == 0 ? null : result;
    }
}
