package com.nifelsnystan.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;

import androidx.core.app.NotificationCompat;

/**
 * Bygger och uppdaterar räknarnotisen.
 * Hopfälld: logotyp, värde och en stor +1. Utfälld: -1, stor +1, +5 och en separerad Börja om-knapp.
 * Räknarens värde lagras i SharedPreferences. R hämtas från appens egen paket (samma som MainActivity).
 */
public class CounterNotifier {
    static final String CHANNEL = "nifels_counter2";
    static final int NOTIF_ID = 4711;
    static final String PREFS = "nifels_counter";
    static final String A_MINUS = "se.nifelsnystan.COUNTER_MINUS1";
    static final String A_PLUS = "se.nifelsnystan.COUNTER_PLUS1";
    static final String A_PLUS5 = "se.nifelsnystan.COUNTER_PLUS5";
    static final String A_RESET = "se.nifelsnystan.COUNTER_RESET";
    static final long CONFIRM_MS = 4000;

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static boolean isArmed(SharedPreferences p) {
        return System.currentTimeMillis() - p.getLong("armedAt", 0) < CONFIRM_MS;
    }

    /** Instruktionen för nästa varv (sparad av appen när Följ mönstret är på). Tom sträng om ingen finns. */
    static String pickInstr(SharedPreferences p, int completed) {
        String raw = p.getString("instrs", "");
        if (raw == null || raw.isEmpty()) return "";
        try {
            JSONArray a = new JSONArray(raw);
            int len = a.length();
            if (len == 0) return "";
            int idx;
            if (p.getBoolean("repeat", false)) idx = completed % len;
            else if (completed < len) idx = completed;
            else return "";
            return a.optString(idx, "");
        } catch (JSONException e) {
            return "";
        }
    }

    static void post(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("active", false)) return;

        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            // Den gamla kanalen var "tyst" (låg prioritet) och döljs av många telefoner på låsskärmen. Därför ny kanal.
            if (!p.getBoolean("chV2", false)) {
                nm.deleteNotificationChannel("nifels_counter");
                p.edit().putBoolean("chV2", true).apply();
            }
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Varvräknare", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("Räknaren i notisfältet och på låsskärmen");
            ch.setSound(null, null);          // ingen ljudsignal
            ch.enableVibration(false);
            ch.enableLights(false);
            ch.setShowBadge(false);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }

        int value = p.getInt("value", 0);
        String label = p.getString("label", "Varv");
        String project = p.getString("project", "");
        String title = label + " " + value;
        String projectText = project.isEmpty() ? "Nifels Nystan" : project;
        String instr = pickInstr(p, value);
        String text = instr.isEmpty() ? projectText : instr; // hopfälld notis visar instruktionen om den finns
        boolean armed = isArmed(p);
        String resetText = armed ? p.getString("sure", "Säker?") : p.getString("reset", "Börja om");

        // Hopfälld vy: logotyp + värde + stor +1
        RemoteViews small = new RemoteViews(c.getPackageName(), R.layout.notification_counter_small);
        small.setTextViewText(R.id.title, title);
        small.setTextViewText(R.id.text, text);
        small.setOnClickPendingIntent(R.id.plus1, action(c, A_PLUS, 2));

        // Utfälld vy: -1, stor +1, +5 och separerad Börja om
        RemoteViews big = new RemoteViews(c.getPackageName(), R.layout.notification_counter_big);
        big.setTextViewText(R.id.title, title);
        big.setTextViewText(R.id.text, projectText);
        big.setTextViewText(R.id.instr, instr);
        big.setViewVisibility(R.id.instr, instr.isEmpty() ? View.GONE : View.VISIBLE);
        big.setOnClickPendingIntent(R.id.minus1, action(c, A_MINUS, 1));
        big.setOnClickPendingIntent(R.id.plus1, action(c, A_PLUS, 2));
        big.setOnClickPendingIntent(R.id.plus5, action(c, A_PLUS5, 3));
        big.setTextViewText(R.id.reset, resetText);
        big.setInt(R.id.reset, "setBackgroundResource", armed ? R.drawable.notif_btn_danger : R.drawable.notif_btn_secondary);
        big.setOnClickPendingIntent(R.id.reset, action(c, A_RESET, 4));

        Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        PendingIntent openPi = PendingIntent.getActivity(c, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_plus)
                .setColor(0xFF8A1C28)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(small)
                .setCustomBigContentView(big)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setContentIntent(openPi);

        nm.notify(NOTIF_ID, b.build());
    }

    private static PendingIntent action(Context c, String action, int requestCode) {
        Intent i = new Intent(c, CounterReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(c, requestCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void cancel(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.cancel(NOTIF_ID);
    }
}
