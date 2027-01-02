package com.ansub.tvhome;

import android.content.SharedPreferences;

// The sums behind the tile grid, apart from the views so the tests can check every size.
// Fixed numbers are for a 1920x1080 screen; scale turns them into the TV's own pixels.
final class HomeGrid {
    private static final int ROW1_TOP = 604, ROW_STEP = 240, BOTTOM_SPACE = 48;
    private static final int MIN_TOP = 400; // more rows push the grid up, but not into the clock

    private HomeGrid() {}

    static int px(int v, float scale) {
        return Math.round(v * scale);
    }

    // A whole number saved on the TV, kept within bounds. One saved as another type counts as not set.
    static int saved(SharedPreferences prefs, String key, int fallback, int min, int max) {
        int v = fallback;
        try { v = prefs.getInt(key, fallback); } catch (ClassCastException ignored) {}
        return Math.max(min, Math.min(max, v));
    }

    // spacing: 0 compact, 1 normal, 2 wide.
    static int gap(int spacing, float scale) {
        return px(24 + 20 * spacing, scale);
    }

    static int width(int available, int columns, int gap) {
        return (available - gap * (columns - 1)) / columns;
    }

    // Tall banners need room below for the focused caption, even at four columns.
    static int rowStep(int height, float scale) {
        return Math.max(px(ROW_STEP, scale), height + px(88, scale));
    }

    // From the top of the first row to the end of the page, with room for the last row to grow on focus.
    static int pageHeight(int rows, int height, int rowStep, float scale) {
        return (rows - 1) * rowStep + height + px(BOTTOM_SPACE, scale);
    }

    // Where the first row starts on the screen. More or taller rows move it up, so they all fit without
    // scrolling, until it reaches the clock. Then the page scrolls.
    static int top(int rows, int height, int rowStep, int screenHeight, float scale) {
        int usual = px(ROW1_TOP, scale) - (rows - 2) * rowStep;
        int fits = screenHeight - pageHeight(rows, height, rowStep, scale);
        return Math.max(px(MIN_TOP, scale), Math.min(usual, fits));
    }

    // Text size of the name on a tile with an icon.
    static int labelSize(int width, float scale) {
        return Math.min(px(24, scale), width / 8);
    }

    // Shrinks part of a tile's icon and the gap under it (together, stack) to what the name leaves free.
    // The name's line gets 1.5 times its text size, enough for descenders and for taller scripts.
    static int shrink(int part, int stack, int height, int labelSize) {
        int room = height - (labelSize * 3 + 1) / 2 - height / 8;
        return stack <= room ? part : part * room / stack;
    }

    // Keep the enlarged tile within the gap and above the caption at every grid size.
    static float zoom(int width, int height, int gap, int captionSpace) {
        return 1f + Math.min(0.25f, Math.min(1.5f * gap / width, 2f * captionSpace / height));
    }
}
