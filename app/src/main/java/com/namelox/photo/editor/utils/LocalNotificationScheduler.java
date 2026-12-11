package com.namelox.photo.editor.utils;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.namelox.photo.editor.R;
import com.namelox.photo.editor.activities.PolishHomeActivity;
import com.namelox.photo.editor.notifications.LocalNotificationReceiver;
import com.namelox.photo.editor.preference.Preference;

/**
 * Manages notification channels and scheduled local creative reminder notifications.
 */
public final class LocalNotificationScheduler {

    public static final String CHANNEL_REMINDERS = "pixora_reminders";
    public static final String CHANNEL_PUSH = "pixora_push_channel";
    private static final int REMINDER_REQUEST_CODE = 4011;
    private static final long REMINDER_DELAY_MS = 24L * 60L * 60L * 1000L; // 24 hours

    private LocalNotificationScheduler() {
    }

    public static void createChannel(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        NotificationChannel reminderChannel = new NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notif_channel_reminders),
                NotificationManager.IMPORTANCE_DEFAULT
        );
        reminderChannel.setDescription(context.getString(R.string.notif_channel_reminders_desc));
        manager.createNotificationChannel(reminderChannel);

        NotificationChannel pushChannel = new NotificationChannel(
                CHANNEL_PUSH,
                context.getString(R.string.notif_channel_push),
                NotificationManager.IMPORTANCE_HIGH
        );
        pushChannel.setDescription(context.getString(R.string.notif_channel_push_desc));
        pushChannel.enableLights(true);
        manager.createNotificationChannel(pushChannel);
    }

    public static boolean canPostNotifications(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public static void scheduleDailyReminder(Context context) {
        if (context == null || !Preference.isLocalReminderEnabled(context)) return;
        createChannel(context);

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        PendingIntent pi = buildReminderPendingIntent(context);
        long triggerAt = System.currentTimeMillis() + REMINDER_DELAY_MS;
        alarmManager.cancel(pi);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        }
    }

    public static void cancelDailyReminder(Context context) {
        if (context == null) return;
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            alarmManager.cancel(buildReminderPendingIntent(context));
        }
    }

    public static void showReminderNotification(Context context, String title, String body) {
        if (context == null || !canPostNotifications(context)) return;
        createChannel(context);

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        Intent openIntent = new Intent(context, PolishHomeActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent contentIntent = PendingIntent.getActivity(context, REMINDER_REQUEST_CODE, openIntent, flags);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_REMINDERS)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setLargeIcon(BitmapFactory.decodeResource(context.getResources(), R.mipmap.ic_launcher_round))
                .setColor(ContextCompat.getColor(context, R.color.mainColor))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(contentIntent);

        manager.notify(REMINDER_REQUEST_CODE, builder.build());
        AnalyticsHelper.logNotificationEvent("local_shown", title);
    }

    private static PendingIntent buildReminderPendingIntent(Context context) {
        Intent intent = new Intent(context, LocalNotificationReceiver.class);
        intent.setAction(LocalNotificationReceiver.ACTION_DAILY_REMINDER);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(context, REMINDER_REQUEST_CODE, intent, flags);
    }
}
