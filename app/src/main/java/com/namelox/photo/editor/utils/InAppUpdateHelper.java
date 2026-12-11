package com.namelox.photo.editor.utils;

import android.app.Activity;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.appupdate.AppUpdateOptions;
import com.google.android.play.core.install.InstallStateUpdatedListener;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.namelox.photo.editor.R;

/**
 * Handles Google Play Flexible In-App Updates safely for the home screen.
 */
public class InAppUpdateHelper {

    private final AppCompatActivity activity;
    private final View snackbarAnchor;
    private final AppUpdateManager appUpdateManager;
    private final ActivityResultLauncher<IntentSenderRequest> updateLauncher;
    private boolean listenerRegistered = false;

    private final InstallStateUpdatedListener installStateListener = state -> {
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            AnalyticsHelper.logAppUpdateAction("downloaded");
            showUpdateReadySnackbar();
        }
    };

    public InAppUpdateHelper(AppCompatActivity activity, View snackbarAnchor) {
        this.activity = activity;
        this.snackbarAnchor = snackbarAnchor;
        this.appUpdateManager = AppUpdateManagerFactory.create(activity);
        this.updateLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.StartIntentSenderForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        AnalyticsHelper.logAppUpdateAction("accepted");
                    } else {
                        AnalyticsHelper.logAppUpdateAction("dismissed");
                    }
                }
        );
    }

    public void checkForUpdate() {
        try {
            if (!listenerRegistered) {
                appUpdateManager.registerListener(installStateListener);
                listenerRegistered = true;
            }
            appUpdateManager.getAppUpdateInfo()
                    .addOnSuccessListener(this::handleUpdateInfo)
                    .addOnFailureListener(e -> AnalyticsHelper.logAppUpdateAction("check_unavailable"));
        } catch (Exception e) {
            AnalyticsHelper.recordException(e);
        }
    }

    private void handleUpdateInfo(AppUpdateInfo info) {
        if (info.installStatus() == InstallStatus.DOWNLOADED) {
            showUpdateReadySnackbar();
            return;
        }
        if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                && info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
            AnalyticsHelper.logAppUpdateAction("available");
            try {
                appUpdateManager.startUpdateFlowForResult(
                        info,
                        updateLauncher,
                        AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
                );
            } catch (Exception e) {
                AnalyticsHelper.recordException(e);
            }
        }
    }

    public void onResume() {
        try {
            appUpdateManager.getAppUpdateInfo().addOnSuccessListener(info -> {
                if (info.installStatus() == InstallStatus.DOWNLOADED) {
                    showUpdateReadySnackbar();
                } else if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
                        && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                    try {
                        appUpdateManager.startUpdateFlowForResult(
                                info,
                                updateLauncher,
                                AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                        );
                    } catch (Exception ignored) {
                    }
                }
            });
        } catch (Exception ignored) {
        }
    }

    private void showUpdateReadySnackbar() {
        if (activity.isFinishing() || activity.isDestroyed() || snackbarAnchor == null) return;
        Snackbar snackbar = Snackbar.make(
                snackbarAnchor,
                R.string.update_downloaded_prompt,
                Snackbar.LENGTH_INDEFINITE
        );
        snackbar.setAction(R.string.update_restart_action, v -> {
            AnalyticsHelper.logAppUpdateAction("complete_restart");
            appUpdateManager.completeUpdate();
        });
        snackbar.setActionTextColor(activity.getResources().getColor(R.color.home_accent_coral));
        snackbar.show();
    }

    public void onDestroy() {
        if (listenerRegistered) {
            try {
                appUpdateManager.unregisterListener(installStateListener);
            } catch (Exception ignored) {
            }
            listenerRegistered = false;
        }
    }
}
