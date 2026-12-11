package com.namelox.photo.editor.activities;

import android.animation.ObjectAnimator;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.Formatter;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.bumptech.glide.Glide;
import com.namelox.photo.editor.R;
import com.namelox.photo.editor.dialog.RateDialog;
import com.namelox.photo.editor.preference.Preference;
import com.namelox.photo.editor.utils.AnalyticsHelper;
import com.namelox.photo.editor.utils.HomeAnimUtils;
import com.namelox.photo.editor.utils.LocalNotificationScheduler;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PolishSettingsActivity extends AppCompatActivity {

    public LinearLayout relativeLayoutShare;
    public LinearLayout relativeLayoutRate;
    public LinearLayout relativeLayoutFeedBack;
    public LinearLayout relativeLayoutPrivacy;
    public LinearLayout relativeLayoutApps;
    private LinearLayout linearLayoutClearCache;
    private TextView textCacheSubtitle;

    private final ExecutorService cacheExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private ObjectAnimator topOrbAnimator;
    private ObjectAnimator bottomOrbAnimator;

    @Override
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().setFlags(1024, 1024);
        setContentView(R.layout.activity_polish_settings);

        View btnBack = findViewById(R.id.buttonSettingsBack);
        this.relativeLayoutShare = findViewById(R.id.linearLayoutShare);
        this.relativeLayoutRate = findViewById(R.id.linearLayoutRate);
        this.relativeLayoutFeedBack = findViewById(R.id.linearLayoutFeedback);
        this.relativeLayoutPrivacy = findViewById(R.id.linearLayoutPrivacy);
        this.relativeLayoutApps = findViewById(R.id.linearLayoutApps);
        this.linearLayoutClearCache = findViewById(R.id.linearLayoutClearCache);
        this.textCacheSubtitle = findViewById(R.id.textCacheSubtitle);
        SwitchCompat switchReminders = findViewById(R.id.switchDailyReminders);
        switchReminders.setChecked(Preference.isLocalReminderEnabled(this));
        switchReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Preference.setLocalReminderEnabled(this, isChecked);
            if (isChecked) {
                LocalNotificationScheduler.scheduleDailyReminder(this);
            } else {
                LocalNotificationScheduler.cancelDailyReminder(this);
            }
            AnalyticsHelper.logNotificationEvent("local_toggle", isChecked ? "enabled" : "disabled");
        });
        findViewById(R.id.linearLayoutReminders).setOnClickListener(v -> switchReminders.toggle());

        AnalyticsHelper.logScreen("settings");
        populateVersionInfo();
        attachAnimations();
        refreshCacheSize();

        btnBack.setOnClickListener(v -> onBackPressed());

        this.relativeLayoutShare.setOnClickListener(view -> {
            Intent myapp = new Intent(Intent.ACTION_SEND);
            myapp.setType("text/plain");
            myapp.putExtra(
                    Intent.EXTRA_TEXT,
                    "Download this awesome app\n https://play.google.com/store/apps/details?id=" + getPackageName() + " \n"
            );
            startActivity(Intent.createChooser(myapp, getString(R.string.settings_share_title)));
        });

        this.relativeLayoutRate.setOnClickListener(view -> new RateDialog(PolishSettingsActivity.this, false).show());

        this.relativeLayoutFeedBack.setOnClickListener(view -> {
            Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
            emailIntent.setData(Uri.parse("mailto:"));
            emailIntent.putExtra(Intent.EXTRA_EMAIL, new String[]{getResources().getString(R.string.email_feedback)});
            emailIntent.putExtra(Intent.EXTRA_TEXT, "");
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name));

            PackageManager packageManager = getPackageManager();
            boolean isIntentSafe = emailIntent.resolveActivity(packageManager) != null;
            if (isIntentSafe) {
                startActivity(emailIntent);
            } else {
                Toast.makeText(this, R.string.email_app_not_installed, Toast.LENGTH_SHORT).show();
            }
        });

        this.linearLayoutClearCache.setOnClickListener(view -> clearAppCache());

        this.relativeLayoutPrivacy.setOnClickListener(view -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.policy_url))));
            } catch (Exception ignored) {
                startActivity(new Intent(PolishSettingsActivity.this, PolicyActivity.class));
            }
        });

        this.relativeLayoutApps.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=pub:" + getString(R.string.developer_account_link))));
            } catch (ActivityNotFoundException anfe) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("http://play.google.com/store/apps/developer?id=" + getString(R.string.developer_account_link))));
            }
        });
    }

    private void populateVersionInfo() {
        String versionName = "1.0";
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (info.versionName != null && !info.versionName.isEmpty()) {
                versionName = info.versionName;
            }
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        TextView versionBadge = findViewById(R.id.textSettingsVersionBadge);
        TextView footer = findViewById(R.id.textSettingsFooter);
        versionBadge.setText("v" + versionName);
        footer.setText(getString(R.string.brand_name) + " Studio • Version " + versionName);
    }

    private void attachAnimations() {
        topOrbAnimator = HomeAnimUtils.startAmbientFloat(findViewById(R.id.settingsOrbTop), 24f, 4200L);
        bottomOrbAnimator = HomeAnimUtils.startAmbientFloat(findViewById(R.id.settingsOrbBottom), 28f, 5000L);

        HomeAnimUtils.attachSpringTouch(findViewById(R.id.buttonSettingsBack));
        HomeAnimUtils.attachSpringTouch(this.relativeLayoutRate);
        HomeAnimUtils.attachSpringTouch(this.relativeLayoutShare);
        HomeAnimUtils.attachSpringTouch(this.relativeLayoutFeedBack);
        HomeAnimUtils.attachSpringTouch(this.linearLayoutClearCache);
        HomeAnimUtils.attachSpringTouch(findViewById(R.id.linearLayoutReminders));
        HomeAnimUtils.attachSpringTouch(this.relativeLayoutApps);
        HomeAnimUtils.attachSpringTouch(this.relativeLayoutPrivacy);

        HomeAnimUtils.animateEntrance(findViewById(R.id.layoutSettingsHeader), 0L);
        HomeAnimUtils.animateEntrance(findViewById(R.id.cardSettingsBrand), 60L);
        HomeAnimUtils.animateEntrance(findViewById(R.id.cardSectionCommunity), 130L);
        HomeAnimUtils.animateEntrance(findViewById(R.id.cardSectionStudio), 200L);
        HomeAnimUtils.animateEntrance(findViewById(R.id.cardSectionLegal), 270L);
    }

    private void refreshCacheSize() {
        cacheExecutor.execute(() -> {
            long bytes = getDirSize(getCacheDir()) + getDirSize(getExternalCacheDir());
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (bytes <= 4096L) {
                    textCacheSubtitle.setText(R.string.settings_cache_empty);
                } else {
                    String formatted = Formatter.formatShortFileSize(this, bytes);
                    textCacheSubtitle.setText(getString(R.string.settings_cache_subtitle_format, formatted));
                }
            });
        });
    }

    private void clearAppCache() {
        Glide.get(this).clearMemory();
        cacheExecutor.execute(() -> {
            try {
                Glide.get(getApplicationContext()).clearDiskCache();
            } catch (Exception ignored) {
            }
            deleteDirContents(getCacheDir());
            deleteDirContents(getExternalCacheDir());
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                textCacheSubtitle.setText(R.string.settings_cache_empty);
                Toast.makeText(PolishSettingsActivity.this, R.string.settings_cache_cleared, Toast.LENGTH_SHORT).show();
            });
        });
    }

    private long getDirSize(File dir) {
        if (dir == null || !dir.exists()) return 0L;
        if (dir.isFile()) return dir.length();
        File[] children = dir.listFiles();
        if (children == null) return 0L;
        long total = 0L;
        for (File child : children) {
            total += getDirSize(child);
        }
        return total;
    }

    private void deleteDirContents(File dir) {
        if (dir == null || !dir.exists()) return;
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File child : children) {
            if (child.isDirectory()) {
                deleteDirContents(child);
            }
            //noinspection ResultOfMethodCallIgnored
            child.delete();
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        if (menuItem.getItemId() == android.R.id.home) {
            onBackPressed();
        }
        return super.onOptionsItemSelected(menuItem);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (topOrbAnimator != null) topOrbAnimator.cancel();
        if (bottomOrbAnimator != null) bottomOrbAnimator.cancel();
        cacheExecutor.shutdownNow();
        super.onDestroy();
    }
}
