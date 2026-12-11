package com.namelox.photo.editor.notifications;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.namelox.photo.editor.R;
import com.namelox.photo.editor.preference.Preference;
import com.namelox.photo.editor.utils.LocalNotificationScheduler;

import java.util.Random;

/**
 * Receives scheduled local reminder alarms and device boot events to surface creative prompts.
 */
public class LocalNotificationReceiver extends BroadcastReceiver {

    public static final String ACTION_DAILY_REMINDER = "com.vortex.pixora.photoeditor.ACTION_DAILY_REMINDER";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String action = intent.getAction();
        if (!Preference.isLocalReminderEnabled(context)) return;

        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            LocalNotificationScheduler.scheduleDailyReminder(context);
            return;
        }

        if (ACTION_DAILY_REMINDER.equals(action)) {
            String[] messages = context.getResources().getStringArray(R.array.local_reminder_messages);
            String body = messages.length > 0
                    ? messages[new Random().nextInt(messages.length)]
                    : context.getString(R.string.notif_default_body);
            LocalNotificationScheduler.showReminderNotification(
                    context,
                    context.getString(R.string.brand_name),
                    body
            );
            LocalNotificationScheduler.scheduleDailyReminder(context);
        }
    }
}
