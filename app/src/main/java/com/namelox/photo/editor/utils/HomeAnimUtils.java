package com.namelox.photo.editor.utils;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/**
 * Shared animation utilities for the studio home screen:
 * tactile spring press feedback, staggered entrance, floating glow orbs, and shimmer sweep.
 */
public final class HomeAnimUtils {

    private HomeAnimUtils() {
    }

    /**
     * Attaches a spring-like scale press animation to any clickable card or button
     * without consuming touch events so standard OnClickListeners still trigger.
     */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachSpringTouch(View target) {
        if (target == null) return;
        target.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate()
                            .scaleX(0.94f)
                            .scaleY(0.94f)
                            .alpha(0.92f)
                            .setDuration(90)
                            .setInterpolator(new DecelerateInterpolator())
                            .start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .alpha(1.0f)
                            .setDuration(260)
                            .setInterpolator(new OvershootInterpolator(1.6f))
                            .start();
                    break;
            }
            return false;
        });
    }

    /**
     * Staggered entrance animation combining alpha fade, upward slide, and subtle scale-up.
     */
    public static void animateEntrance(View target, long delayMs) {
        if (target == null) return;
        target.setAlpha(0f);
        target.setTranslationY(44f);
        target.setScaleX(0.96f);
        target.setScaleY(0.96f);
        target.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(delayMs)
                .setDuration(440)
                .setInterpolator(new DecelerateInterpolator(1.6f))
                .start();
    }

    /**
     * Gentle continuous floating and breathing animation for ambient background glow orbs.
     */
    public static ObjectAnimator startAmbientFloat(View orb, float translationY, long durationMs) {
        PropertyValuesHolder ty = PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, -translationY, translationY);
        PropertyValuesHolder sx = PropertyValuesHolder.ofFloat(View.SCALE_X, 0.94f, 1.08f);
        PropertyValuesHolder sy = PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.94f, 1.08f);
        PropertyValuesHolder alpha = PropertyValuesHolder.ofFloat(View.ALPHA, 0.65f, 1.0f);
        ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(orb, ty, sx, sy, alpha);
        animator.setDuration(durationMs);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setRepeatMode(ValueAnimator.REVERSE);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.start();
        return animator;
    }

    /**
     * Periodically sweeps a diagonal shimmer highlight across the hero container.
     */
    public static void startShimmerSweep(View shimmerView, View container) {
        if (shimmerView == null || container == null) return;
        container.post(() -> {
            int width = container.getWidth();
            if (width <= 0) return;
            shimmerView.setVisibility(View.VISIBLE);
            shimmerView.setRotation(18f);
            runShimmerPass(shimmerView, width);
        });
    }

    private static void runShimmerPass(View shimmerView, int containerWidth) {
        float startX = -shimmerView.getWidth() - containerWidth * 0.25f;
        float endX = containerWidth * 1.25f;
        shimmerView.setTranslationX(startX);
        shimmerView.setAlpha(0.75f);
        shimmerView.animate()
                .translationX(endX)
                .setDuration(1100)
                .setStartDelay(2200)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (shimmerView.isAttachedToWindow()) {
                            runShimmerPass(shimmerView, containerWidth);
                        }
                    }
                })
                .start();
    }
}
