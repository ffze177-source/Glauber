package com.instagrambot.notifications;

import android.content.ComponentName;
import android.content.Intent;
import android.provider.Settings;
import android.text.TextUtils;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import org.json.JSONArray;
import org.json.JSONException;

@CapacitorPlugin(name = "InstagramNotifications")
public class InstagramNotificationsPlugin extends Plugin {
    @PluginMethod
    public void checkAccess(PluginCall call) {
        String enabled = Settings.Secure.getString(getContext().getContentResolver(), "enabled_notification_listeners");
        ComponentName expected = new ComponentName(getContext(), InstagramNotificationListener.class);
        boolean granted = false;
        if (!TextUtils.isEmpty(enabled)) {
            for (String item : enabled.split(":")) {
                ComponentName component = ComponentName.unflattenFromString(item);
                if (expected.equals(component)) { granted = true; break; }
            }
        }
        JSObject result = new JSObject();
        result.put("granted", granted);
        call.resolve(result);
    }

    @PluginMethod
    public void openSettings(PluginCall call) {
        try {
            Intent intent = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("Não foi possível abrir as configurações de notificações.", e);
        }
    }

    @PluginMethod
    public void getNotifications(PluginCall call) {
        String raw = getContext().getSharedPreferences(InstagramNotificationListener.PREFS, 0)
            .getString(InstagramNotificationListener.KEY_NOTIFICATIONS, "[]");
        try {
            JSObject result = new JSObject();
            result.put("notifications", new JSArray(new JSONArray(raw)));
            call.resolve(result);
        } catch (JSONException e) {
            // Recover from malformed or legacy preferences instead of breaking the bridge.
            getContext().getSharedPreferences(InstagramNotificationListener.PREFS, 0)
                .edit()
                .putString(InstagramNotificationListener.KEY_NOTIFICATIONS, "[]")
                .apply();
            JSObject recovered = new JSObject();
            recovered.put("notifications", new JSArray());
            recovered.put("recovered", true);
            call.resolve(recovered);
        }
    }

    @PluginMethod
    public void reply(PluginCall call) {
        String key = call.getString("key");
        String message = call.getString("message");
        if (TextUtils.isEmpty(key) || TextUtils.isEmpty(message)) {
            call.reject("Informe a notificação e o texto da resposta.");
            return;
        }
        if (InstagramNotificationListener.reply(getContext(), key, message)) {
            call.resolve();
        } else {
            call.reject("Esta notificação não oferece uma resposta rápida compatível ou já expirou.");
        }
    }
}
