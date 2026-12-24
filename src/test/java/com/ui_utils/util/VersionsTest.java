package com.ui_utils.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class VersionsTest {
    @ParameterizedTest
    @CsvSource({
            "v2.4.1, 2.4.1, false",
            "v2.4.2, 2.4.1, true",
            "v2.5, 2.4.9, true",
            "v2.10.0, 2.9.0, true",
            "v2.4, 2.4.0, false",
            "v2.4.0, 2.4.1, false",
            "2.4.2-mc1.21.7, 2.4.1, true",
            "nightly, 2.4.1, false",
            "v3.0.0, null, false",
    })
    void comparesTheReleaseTagWithTheInstalledVersion(String latest, String current, boolean newer) {
        assertEquals(newer, Versions.isNewer(latest, current));
    }

    @Test
    void missingVersionIsNeverNewer() {
        assertFalse(Versions.isNewer(null, "2.4.1"));
        assertFalse(Versions.isNewer("v2.4.1", null));
        assertFalse(Versions.isNewer("", "2.4.1"));
    }
}
