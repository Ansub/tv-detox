package com.ansub.tvhome;

import android.content.SharedPreferences;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Locale;

// Checks on the parts of the home screen that don't need a TV: labels, translations, wallpaper
// colours. Run with: sh test.sh. Plain Java, no test framework, so it builds with the same tools
// as the app.
public final class Tests {
    private static int failed;

    private static void check(boolean ok, String what) {
        if (ok) return;
        failed++;
        System.err.println("FAIL: " + what);
    }

    private static void equal(Object got, Object want, String what) {
        check(want.equals(got), what + ": got \"" + got + "\", wanted \"" + want + "\"");
    }

    public static void main(String[] args) {
        grid();
        iconTiles();
        gridTop();
        savedNumbers();
        labels();
        strings();
        wallpapers();
        if (failed > 0) {
            System.err.println(failed + " check(s) failed.");
            System.exit(1);
        }
        System.out.println("All checks passed.");
    }

    static void grid() {
        equal(HomeGrid.width(1152, 6, 29), 167, "default tile width at 720p");
        equal(HomeGrid.width(1152, 7, 29), 139, "seven tiles per row at 720p");
        for (int screen : new int[]{1280, 1920, 3840}) {
            float scale = screen / 1920f;
            int available = screen - 2 * Math.round(96 * scale);
            for (int columns = 4; columns <= 8; columns++) {
                for (int spacing = 0; spacing <= 2; spacing++) {
                    int gap = HomeGrid.gap(spacing, scale);
                    int width = HomeGrid.width(available, columns, gap);
                    int height = width * 9 / 16;
                    int unused = available - width * columns - gap * (columns - 1);
                    check(unused >= 0 && unused < columns, "row fits available space");
                    float grow = HomeGrid.zoom(width, height, gap, Math.round(24 * scale)) - 1;
                    check(grow > 0 && grow * width / 2 < gap, "focus clears adjacent tile");
                    check(grow * height / 2 < Math.round(28 * scale), "focus clears caption");
                }
            }
        }
    }

    // Tiles with an icon above the name: the name always has room for a full line, descenders included.
    static void iconTiles() {
        for (int screen : new int[]{1280, 1920, 3840}) {
            float scale = screen / 1920f;
            for (int columns = 4; columns <= 8; columns++) for (int spacing = 0; spacing <= 2; spacing++) {
                int width = tileWidth(screen, columns, spacing), height = width * 9 / 16;
                int text = HomeGrid.labelSize(width, scale);
                for (int design : new int[]{44, 64}) { // line icon, app icon
                    String what = design + "px icon, " + columns + " columns, spacing " + spacing + " at " + screen;
                    int full = HomeGrid.px(design, scale), under = HomeGrid.px(12, scale);
                    int icon = HomeGrid.shrink(full, full + under, height, text);
                    int gap = HomeGrid.shrink(under, full + under, height, text);
                    check(height - icon - gap >= 1.5f * text, what + ": name fits");
                    check(icon == full || (icon < full && icon >= height * 0.3f), what + ": icon full size, or still a good part of the tile, got " + icon);
                    check(gap > 0 && gap <= under, what + ": gap under the icon, got " + gap);
                    if (columns <= 6) check(icon == full && gap == under, what + ": unchanged up to six columns");
                }
            }
        }
        equal(HomeGrid.shrink(64, 76, 90, 20), 41, "app icon at eight columns, wide, 1080p");
    }

    // Where the rows start: as low as usual, higher when that saves scrolling, never in the clock.
    static void gridTop() {
        for (int screen : new int[]{1280, 1920, 3840}) {
            float scale = screen / 1920f;
            int screenH = screen * 9 / 16, min = HomeGrid.px(400, scale);
            for (int columns = 4; columns <= 8; columns++) for (int spacing = 0; spacing <= 2; spacing++) {
                int height = tileWidth(screen, columns, spacing) * 9 / 16, step = HomeGrid.rowStep(height, scale);
                for (int rows = 2; rows <= 8; rows++) { // always a row of apps and a row of shortcuts
                    String what = rows + " rows, " + columns + " columns, spacing " + spacing + " at " + screen;
                    int page = HomeGrid.pageHeight(rows, height, step, scale);
                    int top = HomeGrid.top(rows, height, step, screenH, scale);
                    int usual = HomeGrid.px(604, scale) - (rows - 2) * step;
                    check(top >= min, what + ": clear of the clock");
                    check(top + page <= screenH || top == min, what + ": scrolls only when it can't fit");
                    if (usual >= min && usual + page <= screenH) equal(top, usual, what + ": usual place when it fits");
                    if (rows == 2) check(top + page <= screenH, what + ": two rows never scroll");
                    if (rows >= 4) check(top + page > screenH, what + ": four rows scroll");
                }
            }
        }
        equal(topAt1080(6, 2), 604, "six columns, two rows: default place");
        equal(topAt1080(6, 3), 400, "six columns, three rows: default place");
        equal(topAt1080(5, 2), 596, "five columns, two rows: up 8px instead of scrolling");
        equal(topAt1080(4, 2), 496, "four columns, two rows: up 108px instead of scrolling");
    }

    private static int tileWidth(int screen, int columns, int spacing) {
        float scale = screen / 1920f;
        return HomeGrid.width(screen - 2 * HomeGrid.px(96, scale), columns, HomeGrid.gap(spacing, scale));
    }

    private static int topAt1080(int columns, int rows) {
        int height = tileWidth(1920, columns, 1) * 9 / 16;
        return HomeGrid.top(rows, height, HomeGrid.rowStep(height, 1f), 1080, 1f);
    }

    // Columns (4 to 8), spacing and clock size (0 to 2) as saved on the TV.
    static void savedNumbers() {
        equal(HomeGrid.saved(prefs(null), "columns", 6, 4, 8), 6, "columns not set");
        equal(HomeGrid.saved(prefs(3), "columns", 6, 4, 8), 4, "too few columns");
        equal(HomeGrid.saved(prefs(99), "columns", 6, 4, 8), 8, "too many columns");
        for (int i = 4; i <= 8; i++) equal(HomeGrid.saved(prefs(i), "columns", 6, 4, 8), i, i + " columns kept");
        equal(HomeGrid.saved(prefs("7"), "columns", 6, 4, 8), 6, "columns saved as text");
        for (String key : new String[]{"spacing", "clockSize"}) {
            equal(HomeGrid.saved(prefs(null), key, 1, 0, 2), 1, key + " not set");
            equal(HomeGrid.saved(prefs(-1), key, 1, 0, 2), 0, key + " too low");
            equal(HomeGrid.saved(prefs(3), key, 1, 0, 2), 2, key + " too high");
            for (int i = 0; i <= 2; i++) equal(HomeGrid.saved(prefs(i), key, 1, 0, 2), i, key + " " + i + " kept");
            equal(HomeGrid.saved(prefs(true), key, 1, 0, 2), 1, key + " saved as true");
        }
    }

    // Preferences holding one value for every key. Like Android's, getInt throws on another type.
    private static SharedPreferences prefs(Object value) {
        return (SharedPreferences) Proxy.newProxyInstance(Tests.class.getClassLoader(),
                new Class<?>[]{SharedPreferences.class}, (p, method, args) -> {
                    if (!method.getName().equals("getInt")) throw new UnsupportedOperationException(method.getName());
                    return value == null ? args[1] : (Integer) value;
                });
    }

    static void labels() {
        // Philips stores "name&DEVICE_TYPE"; everyone else's names are shown as they are.
        equal(Labels.withoutDeviceType("Philips", "Computer&COMPUTER"), "Computer", "Philips device type stripped");
        equal(Labels.withoutDeviceType("philips", "Living room &GAME_CONSOLE"), "Living room", "Philips, any case, trimmed");
        equal(Labels.withoutDeviceType("Philips", "Box&TV"), "Box&TV", "Philips: a two-letter suffix is not a type");
        equal(Labels.withoutDeviceType("Philips", "Hi-fi&audio"), "Hi-fi&audio", "Philips: a lower-case suffix is not a type");
        equal(Labels.withoutDeviceType("Philips", "&COMPUTER"), "&COMPUTER", "Philips: nothing before the & stays");
        equal(Labels.withoutDeviceType("TCL", "Computer&COMPUTER"), "Computer&COMPUTER", "other brands untouched");
        equal(Labels.withoutDeviceType("KONKA", "HDMI 1"), "HDMI 1", "plain name untouched");

        equal(Labels.withoutDeviceType("Philips", "Fire TV Stick&null"), "Fire TV Stick", "Philips missing type");
        equal(Labels.withoutDeviceType("Philips", "Blu-ray&"), "Blu-ray", "Philips empty type");
        equal(Labels.withoutDeviceType("TCL", "Box&null"), "Box&null", "literal suffix elsewhere");

        // The app list from install.sh: commas or spaces, no blanks, no repeats, order kept.
        equal(Labels.packageList("com.netflix.ninja,com.google.android.youtube.tv"),
                Arrays.asList("com.netflix.ninja", "com.google.android.youtube.tv"), "comma list");
        equal(Labels.packageList("  a.b , c.d  e.f,,a.b "), Arrays.asList("a.b", "c.d", "e.f"), "spaces, blanks and repeats");
        equal(Labels.packageList(""), Arrays.<String>asList(), "empty list");
        equal(Labels.packageList(null), Arrays.<String>asList(), "no list");
    }

    static void strings() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.ENGLISH);
            equal(Strings.t("Settings"), "Settings", "English is the source");
            Locale.setDefault(Locale.GERMAN);
            equal(Strings.t("Large"), "Groß", "German clock size");
            for (String typed : new String[]{"Large", "Normal", "Settings", "Network", "laptop", "Mum's box"})
                equal(Strings.inputName(typed), typed, "typed input name stays as typed");
            equal(Strings.inputName("Laptop"), "Laptop", "German preset");
            Locale.setDefault(Locale.FRENCH);
            equal(Strings.inputName("Laptop"), "Ordinateur portable", "French preset");
            equal(Strings.inputName("Soundbar"), "Barre de son", "French preset");
            equal(Strings.inputName("Xbox"), "Xbox", "brand preset without a translation");
            equal(Strings.inputName("Large"), "Large", "typed input name stays as typed in French");
            equal(Strings.t("Settings"), "Paramètres", "French");
            equal(Strings.t("Replace %s"), "Remplacer %s", "French keeps the placeholder");
            equal(Strings.t("Not a label"), "Not a label", "unknown label falls back to English");
            Locale.setDefault(new Locale("pt", "BR"));
            equal(Strings.t("Settings"), "Configurações", "language without a country table uses the language");
            equal(Strings.t("Customize"), "Personalizar", "Portuguese layout menu");
            equal(Strings.t("Tile spacing"), "Espaçamento", "Portuguese tile spacing");
            Locale.setDefault(Locale.TRADITIONAL_CHINESE);
            equal(Strings.t("Settings"), "設定", "zh-TW is Traditional Chinese");
            Locale.setDefault(new Locale.Builder().setLanguage("zh").setScript("Hant").setRegion("CN").build());
            equal(Strings.t("Settings"), "設定", "zh-Hant wins over the country");
            Locale.setDefault(Locale.SIMPLIFIED_CHINESE);
            equal(Strings.t("Settings"), "设置", "zh-CN is Simplified Chinese");
            Locale.setDefault(new Locale("in"));
            equal(Strings.t("Settings"), "Setelan", "Android's old code for Indonesian");
            Locale.setDefault(new Locale("sw"));
            equal(Strings.t("Settings"), "Settings", "language without a table stays English");
        } finally {
            Locale.setDefault(before);
        }
        // Every table has every label, in English's order as far as that can be checked, and none is blank.
        int n = Strings.english().length, replace = Arrays.asList(Strings.english()).indexOf("Replace %s");
        for (java.util.Map.Entry<String, String[]> e : Strings.tables().entrySet()) {
            equal(e.getValue().length, n, e.getKey() + " has as many labels as English");
            for (int i = 0; i < e.getValue().length; i++) {
                String label = e.getValue()[i];
                check(label != null && !label.trim().isEmpty(), e.getKey() + " has a blank label");
                equal(label != null && label.contains("%s"), i == replace, e.getKey() + " placeholder in \"" + label + "\"");
            }
        }
        for (String label : Strings.tables().get("fr"))
            check(label.indexOf('\u2019') < 0, "French uses a plain apostrophe: " + label);
        check(new java.util.HashSet<>(Arrays.asList(Strings.english())).size() == n, "no English label twice");
        for (String label : Strings.english()) check(label != null && !label.trim().isEmpty(), "English has a blank label");
    }

    static void wallpapers() {
        equal(Wallpapers.NAMES.length, Wallpapers.COLORS.length, "one colour set per name");
        for (int i = 0; i < Wallpapers.COLORS.length; i++) {
            equal(Wallpapers.COLORS[i].length, 5, Wallpapers.NAMES[i] + " has three stops and two glows");
            for (int j = 0; j < 3; j++) check((Wallpapers.COLORS[i][j] >>> 24) == 0xFF, Wallpapers.NAMES[i] + " gradient stops are opaque");
        }
        equal(Wallpapers.indexOf("Dusk"), 0, "Dusk is first");
        equal(Wallpapers.indexOf("Gold"), Wallpapers.NAMES.length - 1, "Gold is last");
        equal(Wallpapers.indexOf("No such"), 0, "unknown name is Dusk");
        equal(Wallpapers.indexOf(null), 0, "no name is Dusk");
        // A glow at full strength is the glow's own colour; at zero it's the base.
        equal(Integer.toHexString(Wallpapers.glow(0xFF123456, 0xFF000000)), "ff123456", "full glow");
        equal(Integer.toHexString(Wallpapers.glow(0x00123456, 0xFF654321)), "ff654321", "no glow");
        // A third strength, tripled, is full.
        equal(Integer.toHexString(Wallpapers.glow(0x55FFFFFF, 0xFF000000)), "ffffffff", "a third tripled is full");
        // Half of a 0x10 glow over black: 3 * 0x10/255 is about 0.19, so 0.19 of 0xFF is 0x30.
        equal(Integer.toHexString(Wallpapers.glow(0x10FFFFFF, 0xFF000000)), "ff303030", "partial glow");
    }
}
