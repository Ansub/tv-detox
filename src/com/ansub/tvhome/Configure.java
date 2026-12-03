package com.ansub.tvhome;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

// Settings land here, not on the home screen, so an install call cannot disturb what is on screen.
public class Configure extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        // The manifest's DUMP permission is the gate: adb's shell user holds it, an ordinary app does not.
        Intent in = getIntent();
        String key = text(in, "key", 200);
        String base = text(in, "base", 120);
        // Keeping a new key while dropping its address would send that key to the previous provider.
        if (key != null && (base == null || !Chat.trusted(base))) {
            android.util.Log.w("tvhome", "key ignored: the address was missing or not allowed");
            key = null;
        }
        SharedPreferences.Editor e = getSharedPreferences(Ask.PREFS, 0).edit();
        if (key != null) {
            e.putString(Ask.KEY, key);
            e.putString(Ask.BASE, base);
            String model = text(in, "model", 60);
            // A stored model belongs to the provider it was set with; a new key without one resets it.
            if (model != null) e.putString(Ask.MODEL, model);
            else e.remove(Ask.MODEL);
        }
        // A plain install means "off": a TV left listening would keep listening with no way to notice.
        e.putBoolean(Ask.WAKE, "on".equalsIgnoreCase(text(in, "wake", 3)));
        e.apply();
        finish();
    }

    // An extra is taken only when it is short and non-empty: the TV has no other way to refuse one.
    private static String text(Intent in, String name, int max) {
        String v = in.getStringExtra(name);
        if (v == null) return null;
        v = v.trim();
        if (v.isEmpty() || v.length() > max) {
            android.util.Log.w("tvhome", name + " ignored: empty or too long");
            return null;
        }
        return v;
    }
}
