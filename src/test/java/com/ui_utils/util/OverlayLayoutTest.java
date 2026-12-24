package com.ui_utils.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OverlayLayoutTest {
    @ParameterizedTest
    @ValueSource(ints = {240, 250, 270, 360, 540, 1080})
    void lastRowStaysAboveTheChatField(int screenHeight) {
        OverlayLayout layout = OverlayLayout.of(screenHeight, 200);
        int bottom = layout.rowY(OverlayLayout.ROWS - 1) + layout.buttonHeight();
        assertTrue(bottom < screenHeight - 21, "bottom " + bottom + " for a height of " + screenHeight);
    }

    @Test
    void keepsTheUsualSizesWhenThereIsRoom() {
        assertEquals(new OverlayLayout(145, 16, 20), OverlayLayout.of(540, 392));
    }

    @Test
    void doesNotCoverAContainerInTheDefaultWindow() {
        int containerLeft = (427 - 176) / 2;
        OverlayLayout layout = OverlayLayout.of(240, containerLeft);
        assertTrue(OverlayLayout.MARGIN + layout.buttonWidth() < containerLeft);
    }

    @Test
    void halvesFillTheRow() {
        OverlayLayout layout = OverlayLayout.of(240, 125);
        assertEquals(OverlayLayout.MARGIN + layout.buttonWidth(), layout.secondHalfX() + layout.halfWidth());
        assertTrue(OverlayLayout.MARGIN + layout.halfWidth() < layout.secondHalfX());
    }

    @Test
    void infoPanelMovesToTheCornerWhenItWouldHideTheContainer() {
        OverlayLayout wide = OverlayLayout.of(540, 392);
        assertEquals(153, wide.infoX(960, 392, 159, 56, 34));
        OverlayLayout small = OverlayLayout.of(240, 125);
        assertEquals(427 - 56 - 4, small.infoX(427, 125, 9, 56, 34));
    }
}
