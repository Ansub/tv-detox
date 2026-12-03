package com.ansub.tvhome;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

// Some TVs start their own launcher a few seconds after boot, even when this one is the default
// home, so the TV opens on PatchWall instead. Ask for the screen back once the TV has settled.
// Android 11+ can refuse a start from the background; install.sh turning the old launcher off is
// what makes this stick, this only shortens the wait when the TV lets it through.
public class BootReceiver extends BroadcastReceiver {
    private static final long SETTLE_MS = 6000;

    @Override
    public void onReceive(Context context, Intent intent) {
        final PendingResult pending = goAsync();
        final Context app = context.getApplicationContext();
        new Thread(() -> {
            try { Thread.sleep(SETTLE_MS); } catch (InterruptedException ignored) {}
            try {
                app.startActivity(new Intent(app, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
            } catch (Exception e) {
                // Android 11+ refusing a background start looks exactly like this; the log is the
                // only place it shows, since the TV is by definition showing something else.
                android.util.Log.w("tvhome", "boot start refused: " + e);
            } finally {
                pending.finish();
            }
        }).start();
    }
}
