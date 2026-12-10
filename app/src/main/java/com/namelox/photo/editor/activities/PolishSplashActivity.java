package com.namelox.photo.editor.activities;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.appcompat.app.AppCompatActivity;

import com.namelox.photo.editor.R;
import com.namelox.photo.editor.utils.HomeAnimUtils;

public class PolishSplashActivity extends AppCompatActivity {

    private static final long SPLASH_DURATION_MS = 2100L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ObjectAnimator topOrbAnimator;
    private ObjectAnimator bottomOrbAnimator;
    private ObjectAnimator ringSpinAnimator;
    private ObjectAnimator haloPulseAnimator;
    private ObjectAnimator sparkleOneAnimator;
    private ObjectAnimator sparkleTwoAnimator;
    private ValueAnimator progressAnimator;

    private final Runnable navigateRunnable = this::startToMainActivity;

    @Override
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().setFlags(1024, 1024);
        setContentView(R.layout.activity_polish_splash);

        startSplashAnimations();
        handler.postDelayed(navigateRunnable, SPLASH_DURATION_MS);
    }

    private void startSplashAnimations() {
        topOrbAnimator = HomeAnimUtils.startAmbientFloat(findViewById(R.id.splashOrbTop), 26f, 3600L);
        bottomOrbAnimator = HomeAnimUtils.startAmbientFloat(findViewById(R.id.splashOrbBottom), 30f, 4200L);

        View logoCard = findViewById(R.id.splashLogoCard);
        View glowRing = findViewById(R.id.splashGlowRing);
        View logoHalo = findViewById(R.id.splashLogoHalo);
        View brandRow = findViewById(R.id.splashBrandRow);
        View tagline = findViewById(R.id.textSplashTagline);
        View footer = findViewById(R.id.splashFooter);
        View sparkleOne = findViewById(R.id.splashSparkleOne);
        View sparkleTwo = findViewById(R.id.splashSparkleTwo);

        logoCard.setAlpha(0f);
        logoCard.setScaleX(0.68f);
        logoCard.setScaleY(0.68f);
        logoCard.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(580L)
                .setInterpolator(new OvershootInterpolator(1.35f))
                .start();

        glowRing.setAlpha(0f);
        glowRing.setScaleX(0.75f);
        glowRing.setScaleY(0.75f);
        glowRing.animate()
                .alpha(0.6f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(100L)
                .setDuration(550L)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        ringSpinAnimator = ObjectAnimator.ofFloat(glowRing, View.ROTATION, 0f, 360f);
        ringSpinAnimator.setDuration(5000L);
        ringSpinAnimator.setRepeatCount(ValueAnimator.INFINITE);
        ringSpinAnimator.setInterpolator(new LinearInterpolator());
        ringSpinAnimator.start();

        haloPulseAnimator = ObjectAnimator.ofPropertyValuesHolder(
                logoHalo,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.92f, 1.12f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.92f, 1.12f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.55f, 0.95f)
        );
        haloPulseAnimator.setDuration(1500L);
        haloPulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        haloPulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        haloPulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        haloPulseAnimator.start();

        HomeAnimUtils.animateEntrance(brandRow, 180L);
        HomeAnimUtils.animateEntrance(tagline, 280L);
        HomeAnimUtils.animateEntrance(footer, 360L);

        sparkleOneAnimator = startSparkleTwinkle(sparkleOne, 0L);
        sparkleTwoAnimator = startSparkleTwinkle(sparkleTwo, 450L);

        View progressTrack = findViewById(R.id.splashProgressTrack);
        View progressFill = findViewById(R.id.splashProgressFill);
        progressTrack.post(() -> {
            int targetWidth = progressTrack.getWidth();
            if (targetWidth <= 0 || isFinishing()) return;
            progressAnimator = ValueAnimator.ofInt(Math.max(12, targetWidth / 10), targetWidth);
            progressAnimator.setDuration(SPLASH_DURATION_MS - 260L);
            progressAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
            progressAnimator.addUpdateListener(anim -> {
                ViewGroup.LayoutParams lp = progressFill.getLayoutParams();
                lp.width = (int) anim.getAnimatedValue();
                progressFill.setLayoutParams(lp);
            });
            progressAnimator.start();
        });
    }

    private ObjectAnimator startSparkleTwinkle(View sparkle, long startDelayMs) {
        sparkle.setAlpha(0.25f);
        ObjectAnimator anim = ObjectAnimator.ofPropertyValuesHolder(
                sparkle,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.7f, 1.18f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.7f, 1.18f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 0.25f, 1.0f),
                PropertyValuesHolder.ofFloat(View.ROTATION, -12f, 18f)
        );
        anim.setStartDelay(startDelayMs);
        anim.setDuration(1100L);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setRepeatMode(ValueAnimator.REVERSE);
        anim.setInterpolator(new AccelerateDecelerateInterpolator());
        anim.start();
        return anim;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(navigateRunnable);
        if (topOrbAnimator != null) topOrbAnimator.cancel();
        if (bottomOrbAnimator != null) bottomOrbAnimator.cancel();
        if (ringSpinAnimator != null) ringSpinAnimator.cancel();
        if (haloPulseAnimator != null) haloPulseAnimator.cancel();
        if (sparkleOneAnimator != null) sparkleOneAnimator.cancel();
        if (sparkleTwoAnimator != null) sparkleTwoAnimator.cancel();
        if (progressAnimator != null) progressAnimator.cancel();
        super.onDestroy();
    }

    public void startToMainActivity() {
        if (isFinishing() || isDestroyed()) return;
        startActivity(new Intent(this, PolishHomeActivity.class));
        overridePendingTransition(R.anim.home_splash_fade_in, R.anim.home_splash_fade_out);
        finish();
    }
}
