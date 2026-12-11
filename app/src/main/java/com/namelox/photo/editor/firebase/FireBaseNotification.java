package com.namelox.photo.editor.firebase;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.namelox.photo.editor.R;
import com.namelox.photo.editor.activities.PolishHomeActivity;
import com.namelox.photo.editor.activities.PolishSettingsActivity;
import com.namelox.photo.editor.utils.AnalyticsHelper;
import com.namelox.photo.editor.utils.LocalNotificationScheduler;

import java.util.Map;

public class FireBaseNotification extends FirebaseMessagingService {

    private static final String TAG = "FireBaseNotification";

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        Map<String, String> params = remoteMessage.getData();
        String title = params.get("title");
        String body = params.get("message");
        String screen = params.get("screen");

        if (remoteMessage.getNotification() != null) {
            if (title == null || title.isEmpty()) {
                title = remoteMessage.getNotification().getTitle();
            }
            if (body == null || body.isEmpty()) {
                body = remoteMessage.getNotification().getBody();
            }
        }

        if (title == null || title.isEmpty()) {
            title = getString(R.string.brand_name);
        }
        if (body == null || body.isEmpty()) {
            body = getString(R.string.notif_default_body);
        }

        sendNotification(title, body, screen);
        if (!params.isEmpty()) {
            broadcastNewNotification();
        }
        AnalyticsHelper.logNotificationEvent("push_received", title);
    }

    @Override
    public void onNewToken(@NonNull String token) {
        Log.d(TAG, "Refreshed token: " + token);
    }

    private void sendNotification(String title, String messageBody, String screen) {
        if (!LocalNotificationScheduler.canPostNotifications(this)) {
            return;
        }
        LocalNotificationScheduler.createChannel(this);

        Intent intent = "settings".equalsIgnoreCase(screen)
                ? new Intent(this, PolishSettingsActivity.class)
                : new Intent(this, PolishHomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra("Push Notification", title);
        if (screen != null) {
            intent.putExtra("screen", screen);
        }

        int flags = PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pendingIntent = PendingIntent.getActivity(this, (int) System.currentTimeMillis(), intent, flags);

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) return;

        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(this, LocalNotificationScheduler.CHANNEL_PUSH)
                .setAutoCancel(true)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setColor(ContextCompat.getColor(this, R.color.mainColor))
                .setLargeIcon(BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher_round))
                .setDefaults(Notification.DEFAULT_ALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentTitle(title)
                .setContentText(messageBody)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(messageBody))
                .setContentIntent(pendingIntent);

        int notificationId = (int) (System.currentTimeMillis() & 0x7fffffff);
        notificationManager.notify(notificationId, notificationBuilder.build());
    }

    private void broadcastNewNotification() {
        Intent intent = new Intent("new_notification");
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
    }
}
