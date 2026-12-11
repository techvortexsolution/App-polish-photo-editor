package com.namelox.photo.editor.activities;

import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.namelox.photo.editor.R;
import com.namelox.photo.editor.constants.Constants;
import com.namelox.photo.editor.dialog.RateDialog;
import com.namelox.photo.editor.picker.ImageCaptureManager;
import com.namelox.photo.editor.preference.Preference;
import com.namelox.photo.editor.utils.AnalyticsHelper;
import com.namelox.photo.editor.utils.HomeAnimUtils;

import java.io.File;

public class PhotoShareActivity extends PolishBaseActivity implements View.OnClickListener {

    private File file;
    ImageCaptureManager createImageFile1;
    private ObjectAnimator topOrbAnimator;
    private ObjectAnimator bottomOrbAnimator;

    @Override
    public void onCreate(@Nullable Bundle bundle) {
        super.onCreate(bundle);
        setFullScreen();
        setContentView(R.layout.activity_share_photo);
        createImageFile1 = new ImageCaptureManager(this);
        AnalyticsHelper.logScreen("share");

        Bundle extras = getIntent().getExtras();
        String path = extras != null ? extras.getString("path") : null;
        if (path == null || path.isEmpty()) {
            finish();
            return;
        }
        this.file = new File(path);

        ImageView preview = findViewById(R.id.image_view_preview);
        Glide.with(getApplicationContext()).load(this.file).into(preview);
        preview.setOnClickListener(this);

        View btnBack = findViewById(R.id.imageViewBack);
        View btnHome = findViewById(R.id.imageViewHome);
        View btnSharePrimary = findViewById(R.id.btnSharePrimary);
        View btnEditAnother = findViewById(R.id.btnShareEditAnother);

        btnBack.setOnClickListener(view -> onBackPressed());
        btnHome.setOnClickListener(view -> goHome());
        btnEditAnother.setOnClickListener(view -> goHome());
        btnSharePrimary.setOnClickListener(view -> startAcitivity(PhotoShareActivity.this, view));

        setupAnimations();

        if (!Preference.isRated(this)) {
            new RateDialog(this, false).show();
        }
    }

    private void setupAnimations() {
        topOrbAnimator = HomeAnimUtils.startAmbientFloat(findViewById(R.id.shareOrbTop), 24f, 4400L);
        bottomOrbAnimator = HomeAnimUtils.startAmbientFloat(findViewById(R.id.shareOrbBottom), 28f, 5200L);

        HomeAnimUtils.attachSpringTouch(findViewById(R.id.btnShareBackWrap));
        HomeAnimUtils.attachSpringTouch(findViewById(R.id.btnShareHomeWrap));
        HomeAnimUtils.attachSpringTouch(findViewById(R.id.cardSharePreview));
        HomeAnimUtils.attachSpringTouch(findViewById(R.id.btnSharePrimary));
        HomeAnimUtils.attachSpringTouch(findViewById(R.id.btnShareEditAnother));
        HomeAnimUtils.attachSpringTouch(findViewById(R.id.linear_layout_share_more));
        HomeAnimUtils.attachSpringTouch(findViewById(R.id.linear_layout_instagram));
        HomeAnimUtils.attachSpringTouch(findViewById(R.id.linear_layout_whatsapp));
        HomeAnimUtils.attachSpringTouch(findViewById(R.id.linear_layout_facebook));
        HomeAnimUtils.attachSpringTouch(findViewById(R.id.linear_layout_twitter));
        HomeAnimUtils.attachSpringTouch(findViewById(R.id.linear_layout_messenger));

        HomeAnimUtils.animateEntrance(findViewById(R.id.layoutShareHeader), 0L);
        HomeAnimUtils.animateEntrance(findViewById(R.id.cardSharePreview), 70L);
        HomeAnimUtils.animateEntrance(findViewById(R.id.layoutShareCtaRow), 140L);
        HomeAnimUtils.animateEntrance(findViewById(R.id.cardShareSocial), 210L);
    }

    private void goHome() {
        Intent intent = new Intent(PhotoShareActivity.this, PolishHomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        finish();
    }

    private Uri getShareableFileUri() {
        return FileProvider.getUriForFile(getApplicationContext(), getPackageName() + ".provider", this.file);
    }

    @Override
    public void onDestroy() {
        if (topOrbAnimator != null) topOrbAnimator.cancel();
        if (bottomOrbAnimator != null) bottomOrbAnimator.cancel();
        super.onDestroy();
    }

    @SuppressLint("WrongConstant")
    public void startAcitivity(PhotoShareActivity saveAndShareActivity, View view) {
        try {
            Uri uri = getShareableFileUri();
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            AnalyticsHelper.logPhotoShared("system_chooser");
            saveAndShareActivity.startActivity(Intent.createChooser(intent, getString(R.string.share_primary_cta)));
        } catch (Exception e) {
            Toast.makeText(this, "Fail to sharing", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
    }

    @SuppressLint("WrongConstant")
    @Override
    public void onClick(View view) {
        if (view == null) return;
        int id = view.getId();
        if (id == R.id.image_view_preview) {
            try {
                Intent intent4 = new Intent(Intent.ACTION_VIEW);
                intent4.setDataAndType(getShareableFileUri(), "image/*");
                intent4.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(intent4);
            } catch (Exception ignored) {
            }
            return;
        }
        switch (id) {
            case R.id.linear_layout_facebook:
                sharephotosocialplateforms(getShareableFileUri(), Constants.FACEBOOK);
                break;
            case R.id.linear_layout_instagram:
                sharephotosocialplateforms(getShareableFileUri(), Constants.INSTAGRAM);
                break;
            case R.id.linear_layout_messenger:
                sharephotosocialplateforms(getShareableFileUri(), Constants.MESSEGER);
                break;
            case R.id.linear_layout_twitter:
                sharephotosocialplateforms(getShareableFileUri(), Constants.TWITTER);
                break;
            case R.id.linear_layout_whatsapp:
                sharephotosocialplateforms(getShareableFileUri(), Constants.WHATSAPP);
                break;
            case R.id.linear_layout_share_more:
                startAcitivity(PhotoShareActivity.this, view);
                break;
            default:
                break;
        }
    }

    public void sharephotosocialplateforms(Uri contentUri, String packagestr) {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
        shareIntent.setType("com.instagram.android".equals(packagestr) ? "image/jpeg" : "image/*");
        shareIntent.setPackage(packagestr);
        try {
            AnalyticsHelper.logPhotoShared(packagestr);
            startActivity(shareIntent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.share_app_not_installed, Toast.LENGTH_SHORT).show();
        }
    }

    @SuppressLint("WrongConstant")
    public void sharePhoto(String str) {
        if (isPackageInstalled(this, str)) {
            sharephotosocialplateforms(getShareableFileUri(), str);
            return;
        }
        Toast.makeText(this, "Can't find this App, please download and try it again", Toast.LENGTH_SHORT).show();
        Intent intent2 = new Intent(Intent.ACTION_VIEW);
        intent2.setData(Uri.parse("market://details?id=" + str));
        startActivity(intent2);
    }

    @SuppressLint("WrongConstant")
    public static boolean isPackageInstalled(Context context, String str) {
        try {
            context.getPackageManager().getPackageInfo(str, 128);
            return true;
        } catch (PackageManager.NameNotFoundException unused) {
            return false;
        }
    }
}
