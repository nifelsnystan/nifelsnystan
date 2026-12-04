package com.nifelsnystan.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

/** Tar emot tryck i notisen. Fungerar även när appen är stängd och skärmen låst. */
public class CounterReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(final Context c, Intent i) {
        String a = i.getAction();
        if (a == null) return;

        final SharedPreferences p = CounterNotifier.prefs(c);
        if (!p.getBoolean("active", false)) return;

        int v = p.getInt("value", 0);

        if (CounterNotifier.A_RESET.equals(a)) {
            // Börja om kräver två tryck inom 4 sekunder, så att man inte nollställer av misstag
            if (CounterNotifier.isArmed(p)) {
                p.edit().putInt("value", 0).putLong("armedAt", 0).apply();
                CounterNotifier.post(c);
                CounterPlugin.notifyApp(0);
            } else {
                p.edit().putLong("armedAt", System.currentTimeMillis()).apply();
                CounterNotifier.post(c);
                final PendingResult pr = goAsync();
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (!CounterNotifier.isArmed(p)) CounterNotifier.post(c);
                        pr.finish();
                    }
                }, CounterNotifier.CONFIRM_MS + 100);
            }
            return;
        }

        if (CounterNotifier.A_MINUS.equals(a)) v = Math.max(0, v - 1);
        else if (CounterNotifier.A_PLUS.equals(a)) v += 1;
        else if (CounterNotifier.A_PLUS5.equals(a)) v += 5;
        else return;

        p.edit().putInt("value", v).putLong("armedAt", 0).apply();
        CounterNotifier.post(c);
        CounterPlugin.notifyApp(v); // uppdaterar appen direkt om den är öppen
    }
}
