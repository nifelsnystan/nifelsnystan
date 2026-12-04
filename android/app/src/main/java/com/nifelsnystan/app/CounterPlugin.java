package com.nifelsnystan.app;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.WindowManager;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

/** Brygga mellan appens JavaScript och räknarnotisen. Anropas som Capacitor.Plugins.CounterNotification. */
@CapacitorPlugin(
        name = "CounterNotification",
        permissions = {@Permission(strings = {Manifest.permission.POST_NOTIFICATIONS}, alias = "notifications")}
)
public class CounterPlugin extends Plugin {
    private static CounterPlugin live;

    @Override
    public void load() {
        live = this;
    }

    static void notifyApp(int value) {
        if (live != null) {
            JSObject o = new JSObject();
            o.put("value", value);
            live.notifyListeners("counterChanged", o);
        }
    }

    @PluginMethod
    public void requestNotifPermission(PluginCall call) {
        if (Build.VERSION.SDK_INT < 33 || getPermissionState("notifications") == PermissionState.GRANTED) {
            resolveGranted(call, true);
        } else {
            requestPermissionForAlias("notifications", call, "permissionResult");
        }
    }

    @PermissionCallback
    private void permissionResult(PluginCall call) {
        resolveGranted(call, getPermissionState("notifications") == PermissionState.GRANTED);
    }

    private void resolveGranted(PluginCall call, boolean granted) {
        JSObject o = new JSObject();
        o.put("granted", granted);
        call.resolve(o);
    }

    @PluginMethod
    public void show(PluginCall call) {
        Context c = getContext();
        JSArray instrs = null;
        try {
            instrs = call.getArray("instrs");
        } catch (Exception ignored) {
        }
        SharedPreferences.Editor ed = CounterNotifier.prefs(c).edit();
        if (instrs != null) ed.putString("instrs", instrs.toString()); // instruktion för varje varv (Följ mönstret)
        ed.putBoolean("repeat", Boolean.TRUE.equals(call.getBoolean("repeat", false)));
        ed.apply();
        CounterNotifier.prefs(c).edit()
                .putBoolean("active", true)
                .putInt("value", call.getInt("value", 0))
                .putString("label", call.getString("label", "Varv"))
                .putString("project", call.getString("project", ""))
                .putString("projectId", call.getString("projectId", ""))
                .putString("reset", call.getString("reset", "Börja om"))
                .putString("sure", call.getString("sure", "Säker?"))
                .putLong("armedAt", 0)
                .apply();
        CounterNotifier.post(c);
        call.resolve();
    }

    @PluginMethod
    public void hide(PluginCall call) {
        Context c = getContext();
        CounterNotifier.prefs(c).edit().putBoolean("active", false).apply();
        CounterNotifier.cancel(c);
        call.resolve();
    }

    @PluginMethod
    public void getValue(PluginCall call) {
        SharedPreferences p = CounterNotifier.prefs(getContext());
        JSObject o = new JSObject();
        o.put("active", p.getBoolean("active", false));
        o.put("value", p.getInt("value", 0));
        o.put("label", p.getString("label", "Varv"));
        o.put("projectId", p.getString("projectId", ""));
        call.resolve(o);
    }

    /** Håller skärmen tänd (som när man tittar på film). Används av PDF-läsarens helskärm och räknaren. */
    @PluginMethod
    public void keepAwake(final PluginCall call) {
        final boolean on = Boolean.TRUE.equals(call.getBoolean("on", false));
        getActivity().runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (on) {
                    getActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                } else {
                    getActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
                call.resolve();
            }
        });
    }

    /** Öppnar appens notisinställningar, där man kan slå på visning på låsskärmen. */
    @PluginMethod
    public void openSettings(PluginCall call) {
        Context c = getContext();
        Intent i;
        if (Build.VERSION.SDK_INT >= 26) {
            i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName());
        } else {
            i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.getPackageName()));
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
        call.resolve();
    }
}
