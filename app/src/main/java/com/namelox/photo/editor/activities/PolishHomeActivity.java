package com.namelox.photo.editor.activities;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.karumi.dexter.Dexter;
import com.karumi.dexter.MultiplePermissionsReport;
import com.karumi.dexter.PermissionToken;
import com.karumi.dexter.listener.PermissionRequest;
import com.karumi.dexter.listener.multi.MultiplePermissionsListener;
import com.namelox.photo.editor.R;
import com.namelox.photo.editor.adapters.HomeEffectAdapter;
import com.namelox.photo.editor.adapters.HomeRecentAdapter;
import com.namelox.photo.editor.adapters.HomeSpotlightAdapter;
import com.namelox.photo.editor.adapters.HomeToolAdapter;
import com.namelox.photo.editor.constants.Constants;
import com.namelox.photo.editor.constants.SelectorSettings;
import com.namelox.photo.editor.dialog.DetailsDialog;
import com.namelox.photo.editor.dialog.HomeExitDialog;
import com.namelox.photo.editor.dialog.RateDialog;
import com.namelox.photo.editor.model.HomeFeatureItem;
import com.namelox.photo.editor.module.Module;
import com.namelox.photo.editor.picker.ImageCaptureManager;
import com.namelox.photo.editor.preference.Preference;
import com.namelox.photo.editor.utils.AdsUtils;
import com.namelox.photo.editor.utils.AnalyticsHelper;
import com.namelox.photo.editor.utils.HomeAnimUtils;
import com.namelox.photo.editor.utils.InAppUpdateHelper;
import com.namelox.photo.editor.utils.LocalNotificationScheduler;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PolishHomeActivity extends PolishBaseActivity {

    public static Context contextApp;
    public static final String KEY_DATA_RESULT = "KEY_DATA_RESULT";
    private static final int REQUEST_CODE = 732;
    private static final int REQUEST_CAMERA = 1;
    private static final long SPOTLIGHT_AUTO_SCROLL_MS = 4200L;

    private ImageCaptureManager imageCaptureManager;
    public ArrayList<String> mResults = new ArrayList<>();
    private HomeTools home = HomeTools.EDITOR;
    private Module pendingInitialModule = null;

    private RecyclerView recyclerSpotlight;
    private LinearLayout layoutSpotlightDots;
    private LinearLayoutManager spotlightLayoutManager;
    private int currentSpotlightPos = 0;

    private RecyclerView recyclerProTools;
    private HomeToolAdapter proToolsAdapter;
    private TextView chipAll;
    private TextView chipEnhance;
    private TextView chipTransform;
    private TextView chipCreative;

    private RecyclerView recyclerRecentPhotos;
    private View cardUnlockRecent;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService recentLoaderExecutor = Executors.newSingleThreadExecutor();
    private ObjectAnimator topOrbAnimator;
    private ObjectAnimator bottomOrbAnimator;
    private boolean hasPlayedEntrance = false;
    private InAppUpdateHelper inAppUpdateHelper;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                AnalyticsHelper.logNotificationEvent("permission", isGranted ? "granted" : "denied");
                if (isGranted) {
                    LocalNotificationScheduler.scheduleDailyReminder(this);
                }
            });

    private final Runnable spotlightAutoScrollRunnable = new Runnable() {
        @Override
        public void run() {
            if (recyclerSpotlight != null && recyclerSpotlight.getAdapter() != null) {
                int count = recyclerSpotlight.getAdapter().getItemCount();
                if (count > 1) {
                    currentSpotlightPos = (currentSpotlightPos + 1) % count;
                    recyclerSpotlight.smoothScrollToPosition(currentSpotlightPos);
                    updateSpotlightDots(currentSpotlightPos, count);
                }
            }
            mainHandler.postDelayed(this, SPOTLIGHT_AUTO_SCROLL_MS);
        }
    };

    enum HomeTools {
        EDITOR, COLLAGE, CAMERA
    }

    @Override
    public void onCreate(Bundle bundle) {
        setTheme(R.style.AppTheme_NoActionBar);
        super.onCreate(bundle);
        setFullScreen();
        setContentView(R.layout.activity_polish_home);

        contextApp = this.getApplicationContext();
        this.imageCaptureManager = new ImageCaptureManager(this);

        setupHeaderAndBento();
        setupSpotlightCarousel();
        setupMagicEffectsStrip();
        setupProToolsGrid();
        setupRecentPhotosSection();
        startAmbientAndEntranceAnimations();
        setupNotificationsAndUpdate();
        AnalyticsHelper.logScreen("home");

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                new HomeExitDialog(PolishHomeActivity.this).show();
            }
        });
    }

    private void setupNotificationsAndUpdate() {
        inAppUpdateHelper = new InAppUpdateHelper(this, findViewById(android.R.id.content));
        inAppUpdateHelper.checkForUpdate();

        if (Preference.isLocalReminderEnabled(this)) {
            if (LocalNotificationScheduler.canPostNotifications(this)) {
                LocalNotificationScheduler.scheduleDailyReminder(this);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && !Preference.hasAskedNotificationPermission(this)) {
                Preference.setAskedNotificationPermission(this, true);
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void setupHeaderAndBento() {
        View btnEditor = findViewById(R.id.relative_layout_edit_photo);
        View btnCollage = findViewById(R.id.relative_layout_edit_collage);
        View btnCamera = findViewById(R.id.relative_layout_edit_camera);
        View btnSettings = findViewById(R.id.buttonHomeSettings);
        View btnRate = findViewById(R.id.buttonHomeRate);

        HomeAnimUtils.attachSpringTouch(btnEditor);
        HomeAnimUtils.attachSpringTouch(btnCollage);
        HomeAnimUtils.attachSpringTouch(btnCamera);
        HomeAnimUtils.attachSpringTouch(btnSettings);
        HomeAnimUtils.attachSpringTouch(btnRate);

        btnEditor.setOnClickListener(v -> launchPhotoPickerForTool(null));
        btnCollage.setOnClickListener(v -> goToCollage());
        btnCamera.setOnClickListener(v -> launchCamera());
        btnSettings.setOnClickListener(v -> {
            Intent intent = new Intent(PolishHomeActivity.this, PolishSettingsActivity.class);
            startActivity(intent);
            overridePendingTransition(R.anim.enter, R.anim.exit);
        });
        btnRate.setOnClickListener(v -> new RateDialog(PolishHomeActivity.this, false).show());
    }

    private void setupSpotlightCarousel() {
        recyclerSpotlight = findViewById(R.id.recyclerSpotlight);
        layoutSpotlightDots = findViewById(R.id.layoutSpotlightDots);

        List<HomeFeatureItem> spotlights = new ArrayList<>();
        spotlights.add(new HomeFeatureItem(
                "Neon Spiral",
                "Glowing spirals, shapes & cyberpunk frames",
                "TRENDING",
                R.drawable.ic_neon,
                0xFFFF2E93,
                0xFF7C4DFF,
                Module.NEON,
                HomeFeatureItem.CAT_CREATIVE
        ));
        spotlights.add(new HomeFeatureItem(
                "Drip Art",
                "AI cutout drips & custom studio backdrops",
                "HOT",
                R.drawable.ic_drip,
                0xFFFF5F2E,
                0xFFFF2E6E,
                Module.DRIP,
                HomeFeatureItem.CAT_CREATIVE
        ));
        spotlights.add(new HomeFeatureItem(
                "Angel Wings",
                "Luminous wings with blend & erase control",
                "POPULAR",
                R.drawable.ic_wing,
                0xFF6B38FB,
                0xFF00B4D8,
                Module.WINGS,
                HomeFeatureItem.CAT_CREATIVE
        ));
        spotlights.add(new HomeFeatureItem(
                "DSLR Blur",
                "Portrait depth focus & creamy bokeh",
                "PRO",
                R.drawable.ic_blur,
                0xFF0096C7,
                0xFF00B894,
                Module.BLURE,
                HomeFeatureItem.CAT_ENHANCE
        ));
        spotlights.add(new HomeFeatureItem(
                "Color Splash",
                "Highlight vivid hues on B&W scenes",
                "ART",
                R.drawable.ic_splash,
                0xFFFF9F1C,
                0xFFFF4F19,
                Module.SPLASH,
                HomeFeatureItem.CAT_CREATIVE
        ));

        spotlightLayoutManager = new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false);
        recyclerSpotlight.setLayoutManager(spotlightLayoutManager);
        recyclerSpotlight.setAdapter(new HomeSpotlightAdapter(spotlights, item -> launchPhotoPickerForTool(item.targetModule)));

        PagerSnapHelper snapHelper = new PagerSnapHelper();
        snapHelper.attachToRecyclerView(recyclerSpotlight);

        updateSpotlightDots(0, spotlights.size());
        recyclerSpotlight.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                    mainHandler.removeCallbacks(spotlightAutoScrollRunnable);
                } else if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    View snapped = snapHelper.findSnapView(spotlightLayoutManager);
                    if (snapped != null) {
                        currentSpotlightPos = spotlightLayoutManager.getPosition(snapped);
                        updateSpotlightDots(currentSpotlightPos, spotlights.size());
                    }
                    mainHandler.removeCallbacks(spotlightAutoScrollRunnable);
                    mainHandler.postDelayed(spotlightAutoScrollRunnable, SPOTLIGHT_AUTO_SCROLL_MS);
                }
            }
        });
    }

    private void updateSpotlightDots(int activeIndex, int count) {
        if (layoutSpotlightDots == null) return;
        float density = getResources().getDisplayMetrics().density;
        if (layoutSpotlightDots.getChildCount() != count) {
            layoutSpotlightDots.removeAllViews();
            for (int i = 0; i < count; i++) {
                View dot = new View(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        (int) (6 * density),
                        (int) (6 * density)
                );
                lp.setMarginEnd((int) (5 * density));
                dot.setLayoutParams(lp);
                layoutSpotlightDots.addView(dot);
            }
        }
        for (int i = 0; i < count; i++) {
            View dot = layoutSpotlightDots.getChildAt(i);
            boolean active = i == activeIndex;
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) dot.getLayoutParams();
            lp.width = (int) ((active ? 18 : 6) * density);
            lp.height = (int) (6 * density);
            dot.setLayoutParams(lp);
            GradientDrawable shape = new GradientDrawable();
            shape.setCornerRadius(10 * density);
            shape.setColor(active ? 0xFFFF4F19 : 0x44FFFFFF);
            dot.setBackground(shape);
        }
    }

    private void setupMagicEffectsStrip() {
        RecyclerView recyclerMagic = findViewById(R.id.recyclerMagicEffects);
        List<HomeFeatureItem> effects = new ArrayList<>();
        effects.add(new HomeFeatureItem("Neon", "Glow FX", null, R.drawable.ic_neon, 0xFFFF2E93, 0xFF9B27FF, Module.NEON, HomeFeatureItem.CAT_CREATIVE));
        effects.add(new HomeFeatureItem("Drip", "Cutout", null, R.drawable.ic_drip, 0xFFFF5F2E, 0xFFFF2E6E, Module.DRIP, HomeFeatureItem.CAT_CREATIVE));
        effects.add(new HomeFeatureItem("Wings", "Fantasy", null, R.drawable.ic_wing, 0xFF7C4DFF, 0xFF00D2FF, Module.WINGS, HomeFeatureItem.CAT_CREATIVE));
        effects.add(new HomeFeatureItem("PixLab", "Masks", null, R.drawable.ic_pixlab, 0xFF00D2FF, 0xFF3A7BD5, Module.PIX, HomeFeatureItem.CAT_CREATIVE));
        effects.add(new HomeFeatureItem("Art", "Sketch", null, R.drawable.ic_art, 0xFFFFB300, 0xFFFF4F19, Module.ART, HomeFeatureItem.CAT_CREATIVE));
        effects.add(new HomeFeatureItem("Motion", "Trail FX", null, R.drawable.ic_motion, 0xFF00E676, 0xFF00B4D8, Module.MOTION, HomeFeatureItem.CAT_CREATIVE));
        effects.add(new HomeFeatureItem("Splash", "Color Pop", null, R.drawable.ic_splash, 0xFFFF6B6B, 0xFFFF8E53, Module.SPLASH, HomeFeatureItem.CAT_CREATIVE));
        effects.add(new HomeFeatureItem("Overlay", "Bokeh", null, R.drawable.ic_overlay, 0xFFB79BFF, 0xFFFF2E93, Module.OVERLAY, HomeFeatureItem.CAT_CREATIVE));

        recyclerMagic.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
        recyclerMagic.setAdapter(new HomeEffectAdapter(effects, item -> launchPhotoPickerForTool(item.targetModule)));
    }

    private void setupProToolsGrid() {
        recyclerProTools = findViewById(R.id.recyclerProTools);
        chipAll = findViewById(R.id.chipAll);
        chipEnhance = findViewById(R.id.chipEnhance);
        chipTransform = findViewById(R.id.chipTransform);
        chipCreative = findViewById(R.id.chipCreative);

        List<HomeFeatureItem> tools = new ArrayList<>();
        tools.add(new HomeFeatureItem("Filters", null, null, R.drawable.ic_filter, 0xFFFF6B4A, 0, Module.FILTER, HomeFeatureItem.CAT_ENHANCE));
        tools.add(new HomeFeatureItem("Adjust", null, null, R.drawable.ic_set, 0xFFFFB300, 0, Module.ADJUST, HomeFeatureItem.CAT_ENHANCE));
        tools.add(new HomeFeatureItem("HSL Color", null, null, R.drawable.ic_hsl, 0xFF00E676, 0, Module.HSL, HomeFeatureItem.CAT_ENHANCE));
        tools.add(new HomeFeatureItem("DSLR Blur", null, null, R.drawable.ic_blur, 0xFF00D2FF, 0, Module.BLURE, HomeFeatureItem.CAT_ENHANCE));

        tools.add(new HomeFeatureItem("Crop", null, null, R.drawable.ic_crop, 0xFF5FE3FF, 0, Module.CROP, HomeFeatureItem.CAT_TRANSFORM));
        tools.add(new HomeFeatureItem("Ratio", null, null, R.drawable.ic_ratio, 0xFFB79BFF, 0, Module.RATIO, HomeFeatureItem.CAT_TRANSFORM));
        tools.add(new HomeFeatureItem("Mirror", null, null, R.drawable.ic_mirror, 0xFFFF7EB3, 0, Module.MIRROR, HomeFeatureItem.CAT_TRANSFORM));
        tools.add(new HomeFeatureItem("Square FX", null, null, R.drawable.ic_splash_square, 0xFF4ECDC4, 0, Module.SQ_BG, HomeFeatureItem.CAT_TRANSFORM));

        tools.add(new HomeFeatureItem("Text", null, null, R.drawable.ic_text, 0xFFFFD166, 0, Module.TEXT, HomeFeatureItem.CAT_CREATIVE));
        tools.add(new HomeFeatureItem("Stickers", null, null, R.drawable.ic_sticker, 0xFFFF6B6B, 0, Module.STICKER, HomeFeatureItem.CAT_CREATIVE));
        tools.add(new HomeFeatureItem("Draw", null, null, R.drawable.ic_paint, 0xFF7C4DFF, 0, Module.DRAW, HomeFeatureItem.CAT_CREATIVE));
        tools.add(new HomeFeatureItem("Frames", null, null, R.drawable.ic_frame, 0xFFFF9F1C, 0, Module.BACKGROUND, HomeFeatureItem.CAT_CREATIVE));

        proToolsAdapter = new HomeToolAdapter(tools, item -> launchPhotoPickerForTool(item.targetModule));
        recyclerProTools.setLayoutManager(new GridLayoutManager(this, 4));
        recyclerProTools.setAdapter(proToolsAdapter);

        HomeAnimUtils.attachSpringTouch(chipAll);
        HomeAnimUtils.attachSpringTouch(chipEnhance);
        HomeAnimUtils.attachSpringTouch(chipTransform);
        HomeAnimUtils.attachSpringTouch(chipCreative);

        chipAll.setOnClickListener(v -> selectToolCategory(HomeFeatureItem.CAT_ALL, chipAll));
        chipEnhance.setOnClickListener(v -> selectToolCategory(HomeFeatureItem.CAT_ENHANCE, chipEnhance));
        chipTransform.setOnClickListener(v -> selectToolCategory(HomeFeatureItem.CAT_TRANSFORM, chipTransform));
        chipCreative.setOnClickListener(v -> selectToolCategory(HomeFeatureItem.CAT_CREATIVE, chipCreative));
    }

    private void selectToolCategory(String category, TextView selectedChip) {
        TextView[] chips = {chipAll, chipEnhance, chipTransform, chipCreative};
        int secondary = ContextCompat.getColor(this, R.color.home_text_secondary);
        int white = ContextCompat.getColor(this, R.color.white);
        for (TextView chip : chips) {
            boolean isSelected = chip == selectedChip;
            chip.setBackgroundResource(isSelected ? R.drawable.bg_home_pill_active : R.drawable.bg_home_pill_inactive);
            chip.setTextColor(isSelected ? white : secondary);
        }
        proToolsAdapter.filterByCategory(category);
        recyclerProTools.scheduleLayoutAnimation();
    }

    private void setupRecentPhotosSection() {
        recyclerRecentPhotos = findViewById(R.id.recyclerRecentPhotos);
        cardUnlockRecent = findViewById(R.id.cardUnlockRecent);
        View textOpenGallery = findViewById(R.id.textOpenGallery);

        HomeAnimUtils.attachSpringTouch(cardUnlockRecent);
        HomeAnimUtils.attachSpringTouch(textOpenGallery);

        recyclerRecentPhotos.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
        textOpenGallery.setOnClickListener(v -> launchPhotoPickerForTool(null));
        cardUnlockRecent.setOnClickListener(v -> requestImagePermissionOnlyForRecent());

        refreshRecentPhotos();
    }

    private void refreshRecentPhotos() {
        if (!hasImageReadPermission()) {
            recyclerRecentPhotos.setVisibility(View.GONE);
            cardUnlockRecent.setVisibility(View.VISIBLE);
            return;
        }
        recentLoaderExecutor.execute(() -> {
            List<String> recentPaths = queryRecentDevicePhotos(15);
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (recentPaths.isEmpty()) {
                    recyclerRecentPhotos.setVisibility(View.GONE);
                    cardUnlockRecent.setVisibility(View.GONE);
                } else {
                    cardUnlockRecent.setVisibility(View.GONE);
                    recyclerRecentPhotos.setVisibility(View.VISIBLE);
                    recyclerRecentPhotos.setAdapter(new HomeRecentAdapter(recentPaths, path -> openImageInEditor(path, null)));
                }
            });
        });
    }

    private boolean hasImageReadPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private List<String> queryRecentDevicePhotos(int limit) {
        List<String> paths = new ArrayList<>();
        String[] projection = {MediaStore.Images.Media.DATA};
        try (Cursor cursor = getContentResolver().query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                MediaStore.Images.Media.DATE_ADDED + " DESC"
        )) {
            if (cursor != null) {
                int dataCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
                while (cursor.moveToNext() && paths.size() < limit) {
                    String path = cursor.getString(dataCol);
                    if (path != null && new File(path).exists()) {
                        paths.add(path);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return paths;
    }

    private void requestImagePermissionOnlyForRecent() {
        requestImageReadPermission(() -> refreshRecentPhotos());
    }

    private void startAmbientAndEntranceAnimations() {
        topOrbAnimator = HomeAnimUtils.startAmbientFloat(findViewById(R.id.viewOrbTop), 26f, 4400L);
        bottomOrbAnimator = HomeAnimUtils.startAmbientFloat(findViewById(R.id.viewOrbBottom), 32f, 5200L);
        HomeAnimUtils.startShimmerSweep(
                findViewById(R.id.viewHeroShimmer),
                findViewById(R.id.relative_layout_edit_photo)
        );

        if (!hasPlayedEntrance) {
            hasPlayedEntrance = true;
            HomeAnimUtils.animateEntrance(findViewById(R.id.layoutHomeHeader), 0L);
            HomeAnimUtils.animateEntrance(findViewById(R.id.layoutHeroBento), 70L);
            HomeAnimUtils.animateEntrance(findViewById(R.id.layoutSpotlightSection), 150L);
            HomeAnimUtils.animateEntrance(findViewById(R.id.layoutMagicSection), 220L);
            HomeAnimUtils.animateEntrance(findViewById(R.id.layoutToolsSection), 280L);
            HomeAnimUtils.animateEntrance(findViewById(R.id.layoutRecentSection), 340L);
        }
    }

    private String[] requiredImagePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return new String[]{Manifest.permission.READ_MEDIA_IMAGES};
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
        } else {
            return new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE};
        }
    }

    private void requestImageReadPermission(Runnable onGranted) {
        Dexter.withContext(PolishHomeActivity.this)
                .withPermissions(requiredImagePermissions())
                .withListener(new MultiplePermissionsListener() {
                    @Override
                    public void onPermissionsChecked(MultiplePermissionsReport report) {
                        if (report.areAllPermissionsGranted()) {
                            onGranted.run();
                        } else if (report.isAnyPermissionPermanentlyDenied()) {
                            DetailsDialog.showDetailsDialog(PolishHomeActivity.this);
                        }
                    }

                    @Override
                    public void onPermissionRationaleShouldBeShown(List<PermissionRequest> list, PermissionToken token) {
                        token.continuePermissionRequest();
                    }
                })
                .withErrorListener(err -> Toast.makeText(PolishHomeActivity.this, "Error occurred!", Toast.LENGTH_SHORT).show())
                .onSameThread()
                .check();
    }

    private void launchPhotoPickerForTool(@Nullable Module targetModule) {
        AnalyticsHelper.logToolSelected("home", targetModule != null ? targetModule.name().toLowerCase() : "editor");
        requestImageReadPermission(() -> {
            home = HomeTools.EDITOR;
            pendingInitialModule = targetModule;
            Intent intent = new Intent(PolishHomeActivity.this, PickerActivity.class);
            intent.putExtra(SelectorSettings.SELECTOR_MAX_IMAGE_NUMBER, 1);
            intent.putExtra(SelectorSettings.SELECTOR_MIN_IMAGE_SIZE, 1);
            intent.putStringArrayListExtra(SelectorSettings.SELECTOR_INITIAL_SELECTED_LIST, mResults);
            startActivityForResult(intent, REQUEST_CODE);
            overridePendingTransition(R.anim.enter, R.anim.exit);
        });
    }

    private void goToCollage() {
        AnalyticsHelper.logToolSelected("home", "collage");
        requestImageReadPermission(() -> {
            home = HomeTools.COLLAGE;
            pendingInitialModule = null;
            Intent intent = new Intent(PolishHomeActivity.this, PickerActivity.class);
            intent.putExtra(SelectorSettings.SELECTOR_MAX_IMAGE_NUMBER, 9);
            intent.putExtra(SelectorSettings.SELECTOR_MIN_IMAGE_SIZE, 2);
            intent.putStringArrayListExtra(SelectorSettings.SELECTOR_INITIAL_SELECTED_LIST, mResults);
            startActivityForResult(intent, REQUEST_CODE);
            overridePendingTransition(R.anim.enter, R.anim.exit);
        });
    }

    private void launchCamera() {
        AnalyticsHelper.logToolSelected("home", "camera");
        String[] arrPermissionsCamera = Build.VERSION.SDK_INT >= 29
                ? new String[]{Manifest.permission.CAMERA}
                : new String[]{Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE};

        Dexter.withContext(PolishHomeActivity.this)
                .withPermissions(arrPermissionsCamera)
                .withListener(new MultiplePermissionsListener() {
                    @Override
                    public void onPermissionsChecked(MultiplePermissionsReport report) {
                        if (report.areAllPermissionsGranted()) {
                            home = HomeTools.CAMERA;
                            pendingInitialModule = null;
                            try {
                                ActivityCompat.startActivityForResult(
                                        PolishHomeActivity.this,
                                        imageCaptureManager.dispatchTakePictureIntent(),
                                        REQUEST_CAMERA,
                                        null
                                );
                            } catch (IOException | ActivityNotFoundException e) {
                                e.printStackTrace();
                            }
                        } else if (report.isAnyPermissionPermanentlyDenied()) {
                            DetailsDialog.showDetailsDialog(PolishHomeActivity.this);
                        }
                    }

                    @Override
                    public void onPermissionRationaleShouldBeShown(List<PermissionRequest> list, PermissionToken token) {
                        token.continuePermissionRequest();
                    }
                })
                .withErrorListener(err -> Toast.makeText(getApplicationContext(), "Error occurred!", Toast.LENGTH_SHORT).show())
                .onSameThread()
                .check();
    }

    private void openImageInEditor(String imagePath, @Nullable Module initialModule) {
        Glide.with(this)
                .asBitmap()
                .load("file:///" + imagePath)
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap bt, @Nullable Transition<? super Bitmap> transition) {
                        try {
                            Constants.iBitmap = bt;
                            Intent intent = new Intent(PolishHomeActivity.this, PolishEditorActivity.class);
                            intent.putExtra("done", "done");
                            if (initialModule != null) {
                                intent.putExtra(PolishEditorActivity.EXTRA_INITIAL_MODULE, initialModule.name());
                            }
                            startActivityForResult(intent, 900);
                            overridePendingTransition(R.anim.enter, R.anim.exit);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {
                    }
                });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) {
            return;
        }
        if (home == HomeTools.COLLAGE) {
            if (data != null) {
                ArrayList<String> listExtra = data.getStringArrayListExtra(SelectorSettings.SELECTOR_RESULTS);
                this.mResults = listExtra;
                if (listExtra != null && listExtra.size() == 1) {
                    Toast.makeText(this, getResources().getString(R.string.no_result_found), Toast.LENGTH_SHORT).show();
                } else if (listExtra != null && listExtra.size() > 1) {
                    Intent intent = new Intent(this, PolishCollageActivity.class);
                    intent.putStringArrayListExtra(KEY_DATA_RESULT, mResults);
                    startActivity(intent);
                    overridePendingTransition(R.anim.enter, R.anim.exit);
                }
            }
        } else if (home == HomeTools.EDITOR) {
            if (data != null) {
                ArrayList<String> listExtra = data.getStringArrayListExtra(SelectorSettings.SELECTOR_RESULTS);
                this.mResults = listExtra;
                if (listExtra != null && !listExtra.isEmpty()) {
                    Module moduleToOpen = pendingInitialModule;
                    pendingInitialModule = null;
                    openImageInEditor(listExtra.get(0), moduleToOpen);
                }
            }
        } else if (home == HomeTools.CAMERA) {
            if (this.imageCaptureManager == null) {
                this.imageCaptureManager = new ImageCaptureManager(this);
            }
            mainHandler.post(() -> PolishHomeActivity.this.imageCaptureManager.galleryAddPic());
            Intent intent2 = new Intent(getApplicationContext(), PolishEditorActivity.class);
            intent2.putExtra(KEY_DATA_RESULT, this.imageCaptureManager.getCurrentPhotoPath());
            startActivity(intent2);
            overridePendingTransition(R.anim.enter, R.anim.exit);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshRecentPhotos();
        mainHandler.removeCallbacks(spotlightAutoScrollRunnable);
        mainHandler.postDelayed(spotlightAutoScrollRunnable, SPOTLIGHT_AUTO_SCROLL_MS);

        if (inAppUpdateHelper != null) {
            inAppUpdateHelper.onResume();
        }

        if (AdsUtils.isNetworkAvailabel(getApplicationContext())) {
            if (!Preference.isRated(getApplicationContext()) && Preference.getCounter(getApplicationContext()) % 6 == 0) {
                new RateDialog(this, false).show();
            }
            Preference.increateCounter(getApplicationContext());
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        mainHandler.removeCallbacks(spotlightAutoScrollRunnable);
    }

    public void takePhotoFromCamera() {
        try {
            startActivityForResult(this.imageCaptureManager.dispatchTakePictureIntent(), REQUEST_CAMERA);
        } catch (IOException | ActivityNotFoundException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (inAppUpdateHelper != null) inAppUpdateHelper.onDestroy();
        if (topOrbAnimator != null) topOrbAnimator.cancel();
        if (bottomOrbAnimator != null) bottomOrbAnimator.cancel();
        recentLoaderExecutor.shutdownNow();
        super.onDestroy();
    }

    public static Context getAppContext() {
        return contextApp;
    }
}
