package com.ansub.tvhome;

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
                for (int spacing : new int[]{24, 44, 64}) {
                    int gap = Math.round(spacing * scale);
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
            Locale.setDefault(Locale.FRENCH);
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
        // No table is longer than the English one (a shorter one falls back to English), and no label is blank.
        int n = Strings.english().length;
        for (java.util.Map.Entry<String, String[]> e : Strings.tables().entrySet()) {
            check(e.getValue().length <= n, e.getKey() + " has more labels than English");
            for (String label : e.getValue()) check(label != null && !label.trim().isEmpty(), e.getKey() + " has a blank label");
        }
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
