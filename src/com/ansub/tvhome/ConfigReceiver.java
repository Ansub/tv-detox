package com.ansub.tvhome;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * Takes the home screen's setup from install.sh:
 *   am broadcast -f 0x20 -n com.ansub.tvhome/.ConfigReceiver --es apps "..." --es quick "..." --es clock 12|24|auto
 *
 * The manifest guards this receiver with android.permission.DUMP, which the adb shell holds and
 * ordinary apps cannot get, so other apps on the TV cannot rewrite this setup. (MainActivity used
 * to read these extras from its own launch intent, and any app can start the HOME activity.)
 */
public final class ConfigReceiver extends BroadcastReceiver {
    static final String PREFS = "config";
    static final String PREF_CLOCK = "clock", PREF_FAKE_INPUTS = "fakeinputs", PREF_HIDDEN_INPUTS = "hiddeninputs";
    /** Bumped on every accepted change; MainActivity listens for it and redraws. */
    static final String PREF_VERSION = "configversion";
    static final String FAKE_INPUT_PKG = "com.ansub.fakeinput";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String apps = intent.getStringExtra("apps");
        String quick = intent.getStringExtra("quick");
        String clock = intent.getStringExtra("clock");
        String fake = intent.getStringExtra("fakeinputs");
        if (apps == null && quick == null && clock == null && fake == null) return;

        SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
        SharedPreferences.Editor e = prefs.edit();
        if (apps != null) {
            apps = apps.trim();
            if (apps.isEmpty() || apps.equalsIgnoreCase("auto")) e.remove("apps");
            else e.putString("apps", apps);
        }
        if (quick != null) {
            quick = quick.trim();
            if (quick.isEmpty() || quick.equalsIgnoreCase("none")) e.remove("quick");
            else e.putString("quick", quick);
        }
        if (clock != null) {
            clock = clock.trim();
            if (clock.isEmpty() || clock.equalsIgnoreCase("auto")) e.remove(PREF_CLOCK);
            else if (clock.equals("12") || clock.equals("24")) e.putString(PREF_CLOCK, clock);
        }
        // Set only by install.sh's FAKE_INPUT=1, for an emulator, which has no HDMI ports.
        if (fake != null) {
            if (fake.trim().equals("1")) {
                e.putString(PREF_FAKE_INPUTS, "1");
                // An input taken off the home screen stays off; put the test input back.
                Set<String> hidden = new HashSet<>();
                for (String id : prefs.getString(PREF_HIDDEN_INPUTS, "").split("\n"))
                    if (!id.isEmpty() && !id.startsWith(FAKE_INPUT_PKG + "/")) hidden.add(id);
                e.putString(PREF_HIDDEN_INPUTS, android.text.TextUtils.join("\n", new TreeSet<>(hidden)));
            } else e.remove(PREF_FAKE_INPUTS);
        }
        e.putLong(PREF_VERSION, prefs.getLong(PREF_VERSION, 0) + 1);
        e.commit(); // written before the broadcast finishes, so the next start sees it
        // Tells install.sh the setup was received (am prints "result=1"). An older home screen without this
        // receiver leaves the result at 0, so install.sh can say so instead of silently ignoring the setup.
        setResultCode(1);
    }
}
