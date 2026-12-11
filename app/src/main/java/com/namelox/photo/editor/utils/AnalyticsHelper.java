package com.namelox.photo.editor.utils;

import android.content.Context;
import android.os.Bundle;

import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.crashlytics.FirebaseCrashlytics;

/**
 * Centralized wrapper for Firebase Analytics events and Firebase Crashlytics logging/breadcrumbs.
 */
public final class AnalyticsHelper {

    private static FirebaseAnalytics firebaseAnalytics;

    private AnalyticsHelper() {
    }

    public static void init(Context context) {
        if (context == null) return;
        try {
            Context appCtx = context.getApplicationContext();
            firebaseAnalytics = FirebaseAnalytics.getInstance(appCtx);
            FirebaseCrashlytics crashlytics = FirebaseCrashlytics.getInstance();
            crashlytics.setCrashlyticsCollectionEnabled(true);
            crashlytics.setCustomKey("brand", "Pixora");
            crashlytics.setCustomKey("package_id", appCtx.getPackageName());
        } catch (Exception ignored) {
        }
    }

    public static void logScreen(String screenName) {
        if (screenName == null) return;
        try {
            FirebaseCrashlytics.getInstance().log("Screen: " + screenName);
            if (firebaseAnalytics != null) {
                Bundle params = new Bundle();
                params.putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName);
                params.putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenName);
                firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, params);
            }
        } catch (Exception ignored) {
        }
    }

    public static void logToolSelected(String source, String toolName) {
        try {
            FirebaseCrashlytics.getInstance().log("Tool[" + source + "]: " + toolName);
            if (firebaseAnalytics != null) {
                Bundle params = new Bundle();
                params.putString("source", source);
                params.putString("tool_name", toolName);
                firebaseAnalytics.logEvent("tool_selected", params);
            }
        } catch (Exception ignored) {
        }
    }

    public static void logPhotoSaved(String mode) {
        try {
            FirebaseCrashlytics.getInstance().log("PhotoSaved: " + mode);
            if (firebaseAnalytics != null) {
                Bundle params = new Bundle();
                params.putString("mode", mode);
                firebaseAnalytics.logEvent("photo_saved", params);
            }
        } catch (Exception ignored) {
        }
    }

    public static void logPhotoShared(String target) {
        try {
            FirebaseCrashlytics.getInstance().log("PhotoShared: " + target);
            if (firebaseAnalytics != null) {
                Bundle params = new Bundle();
                params.putString(FirebaseAnalytics.Param.CONTENT_TYPE, "image");
                params.putString(FirebaseAnalytics.Param.METHOD, target);
                firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SHARE, params);
            }
        } catch (Exception ignored) {
        }
    }

    public static void logAppUpdateAction(String status) {
        try {
            FirebaseCrashlytics.getInstance().log("InAppUpdate: " + status);
            if (firebaseAnalytics != null) {
                Bundle params = new Bundle();
                params.putString("status", status);
                firebaseAnalytics.logEvent("in_app_update", params);
            }
        } catch (Exception ignored) {
        }
    }

    public static void logNotificationEvent(String type, String detail) {
        try {
            FirebaseCrashlytics.getInstance().log("Notification[" + type + "]: " + detail);
            if (firebaseAnalytics != null) {
                Bundle params = new Bundle();
                params.putString("type", type);
                params.putString("detail", detail);
                firebaseAnalytics.logEvent("notification_event", params);
            }
        } catch (Exception ignored) {
        }
    }

    public static void recordException(Throwable throwable) {
        if (throwable == null) return;
        try {
            FirebaseCrashlytics.getInstance().recordException(throwable);
        } catch (Exception ignored) {
        }
    }
}
