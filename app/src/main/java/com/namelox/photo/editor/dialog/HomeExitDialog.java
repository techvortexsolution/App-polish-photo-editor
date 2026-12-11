package com.namelox.photo.editor.dialog;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.OvershootInterpolator;

import com.namelox.photo.editor.R;
import com.namelox.photo.editor.preference.Preference;
import com.namelox.photo.editor.utils.AnalyticsHelper;
import com.namelox.photo.editor.utils.HomeAnimUtils;

/**
 * Styled Dark Studio exit confirmation dialog shown when pressing Back on the home screen.
 */
public class HomeExitDialog extends Dialog {

    private final Activity activity;

    public HomeExitDialog(Activity activity) {
        super(activity);
        this.activity = activity;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_home_exit);

        if (getWindow() != null) {
            getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }

        View card = findViewById(R.id.exitDialogCard);
        View btnRate = findViewById(R.id.btnExitRate);
        View btnStay = findViewById(R.id.btnExitStay);
        View btnLeave = findViewById(R.id.btnExitLeave);

        if (Preference.isRated(activity)) {
            btnRate.setVisibility(View.GONE);
        }

        HomeAnimUtils.attachSpringTouch(btnRate);
        HomeAnimUtils.attachSpringTouch(btnStay);
        HomeAnimUtils.attachSpringTouch(btnLeave);

        card.setScaleX(0.9f);
        card.setScaleY(0.9f);
        card.setAlpha(0f);
        card.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(260L)
                .setInterpolator(new OvershootInterpolator(1.25f))
                .start();

        findViewById(R.id.exitDialogOverlay).setOnClickListener(v -> dismiss());
        card.setOnClickListener(v -> {
            // Prevent clicks inside card from dismissing overlay
        });

        btnRate.setOnClickListener(v -> {
            dismiss();
            AnalyticsHelper.logToolSelected("exit_dialog", "rate_us");
            new RateDialog(activity, false).show();
        });

        btnStay.setOnClickListener(v -> {
            AnalyticsHelper.logToolSelected("exit_dialog", "stay");
            dismiss();
        });

        btnLeave.setOnClickListener(v -> {
            AnalyticsHelper.logToolSelected("exit_dialog", "exit_app");
            dismiss();
            activity.finish();
        });
    }
}
