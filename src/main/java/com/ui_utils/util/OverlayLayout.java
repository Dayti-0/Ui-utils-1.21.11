package com.ui_utils.util;

/**
 * Sizes of the inventory overlay. At large GUI scales the screen is small (427 x 240 in the default
 * window): the buttons shrink so they neither cover the container nor run under the chat field.
 *
 * @param buttonWidth  Width of a full row
 * @param buttonHeight Height of a button
 * @param rowStep      Distance between the top of two rows
 */
public record OverlayLayout(int buttonWidth, int buttonHeight, int rowStep) {
    public static final int MARGIN = 4;
    public static final int SPACING = 2;
    public static final int ROWS = 12;

    private static final int MAX_WIDTH = 145;
    private static final int MIN_WIDTH = 100;
    private static final int MAX_STEP = 20;
    private static final int MIN_STEP = 12;
    private static final int MAX_HEIGHT = 16;
    // Chat field at the bottom of the screen, with its border
    private static final int CHAT_HEIGHT = 23;

    /**
     * @param screenHeight  Height of the screen
     * @param containerLeft Left edge of the container (or book) in the middle of the screen
     */
    public static OverlayLayout of(int screenHeight, int containerLeft) {
        int width = clamp(containerLeft - 2 * MARGIN, MIN_WIDTH, MAX_WIDTH);
        int step = clamp((screenHeight - MARGIN - CHAT_HEIGHT) / ROWS, MIN_STEP, MAX_STEP);
        return new OverlayLayout(width, Math.min(MAX_HEIGHT, step - SPACING), step);
    }

    public int rowY(int row) {
        return MARGIN + row * rowStep;
    }

    public int halfWidth() {
        return (buttonWidth - SPACING) / 2;
    }

    /** Left edge of the second button of a row split in two. */
    public int secondHalfX() {
        return MARGIN + buttonWidth - halfWidth();
    }

    /**
     * Left edge of the info panel: beside the buttons, or in the right corner of the screen
     * when it would hide the container.
     */
    public int infoX(int screenWidth, int containerLeft, int containerTop, int panelWidth, int panelHeight) {
        int beside = MARGIN + buttonWidth + MARGIN;
        boolean free = beside + panelWidth < containerLeft || MARGIN + panelHeight < containerTop;
        return free ? beside : screenWidth - panelWidth - MARGIN;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
