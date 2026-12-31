package com.ansub.tvhome;

final class HomeGrid {
    private HomeGrid() {}

    static int width(int available, int columns, int gap) {
        return (available - gap * (columns - 1)) / columns;
    }

    // Keep the enlarged tile within the gap and above the caption at every grid size.
    static float zoom(int width, int height, int gap, int captionSpace) {
        return 1f + Math.min(0.25f, Math.min(1.5f * gap / width, 2f * captionSpace / height));
    }
}
