package com.instagrambot.notifications;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.app.RemoteInput;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class InstagramNotificationListener extends NotificationListenerService {
    static final String PREFS = "instagram_notification_bridge";
    static final String KEY_NOTIFICATIONS = "recent_notifications";
    private static final String INSTAGRAM_PACKAGE = "com.instagram.android";
    private static final int MAX_ITEMS = 60;
    private static final ConcurrentHashMap<String, Notification> ACTIVE = new ConcurrentHashMap<>();

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || !INSTAGRAM_PACKAGE.equals(sbn.getPackageName())) return;
        Notification notification = sbn.getNotification();
        if (notification == null) return;
        ACTIVE.put(sbn.getKey(), notification);
        CharSequence title = notification.extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence body = notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if (TextUtils.isEmpty(body)) body = notification.extras.getCharSequence(Notification.EXTRA_TEXT);
        boolean canReply = findReplyInputs(notification) != null;
        JSONObject item = new JSONObject();
        try {
            item.put("key", sbn.getKey());
            item.put("title", title == null ? "Instagram" : title.toString());
            String notificationText = body == null ? "" : body.toString();
            item.put("text", notificationText);
            String audioProbe = ((title == null ? "" : title.toString()) + " " + notificationText).toLowerCase(java.util.Locale.ROOT);
            item.put("isAudio", audioProbe.matches("(?s).*(\\baudio\\b|áudio|voice message|mensagem de voz|mensagem de áudio|🎤).*"));
            item.put("postedAt", sbn.getPostTime());
            item.put("canReply", canReply);
            item.put("packageName", INSTAGRAM_PACKAGE);
            append(getApplicationContext(), item);
        } catch (JSONException ignored) { }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn != null) ACTIVE.remove(sbn.getKey());
    }

    private static RemoteInput[] findReplyInputs(Notification notification) {
        if (notification.actions == null) return null;
        for (Notification.Action action : notification.actions) {
            RemoteInput[] inputs = action.getRemoteInputs();
            if (inputs != null && inputs.length > 0 && action.actionIntent != null) return inputs;
        }
        return null;
    }

    static boolean reply(Context context, String key, String message) {
        Notification notification = ACTIVE.get(key);
        if (notification == null || notification.actions == null) return false;
        for (Notification.Action action : notification.actions) {
            RemoteInput[] inputs = action.getRemoteInputs();
            if (inputs == null || inputs.length == 0 || action.actionIntent == null) continue;
            Bundle results = new Bundle();
            for (RemoteInput input : inputs) results.putCharSequence(input.getResultKey(), message);
            Intent fillIn = new Intent();
            RemoteInput.addResultsToIntent(inputs, fillIn, results);
            try {
                action.actionIntent.send(context, 0, fillIn);
                return true;
            } catch (PendingIntent.CanceledException ignored) {
                return false;
            }
        }
        return false;
    }

    private static synchronized void append(Context context, JSONObject item) {
        JSONArray old;
        try {
            old = new JSONArray(context.getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_NOTIFICATIONS, "[]"));
        } catch (JSONException e) { old = new JSONArray(); }
        JSONArray next = new JSONArray();
        try {
            for (int i = 0; i < old.length(); i++) {
                JSONObject existing = old.optJSONObject(i);
                if (existing != null && !item.optString("key").equals(existing.optString("key"))) next.put(existing);
            }
            next.put(item);
            JSONArray trimmed = new JSONArray();
            for (int i = Math.max(0, next.length() - MAX_ITEMS); i < next.length(); i++) trimmed.put(next.get(i));
            context.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_NOTIFICATIONS, trimmed.toString()).apply();
        } catch (JSONException ignored) { }
    }
}
