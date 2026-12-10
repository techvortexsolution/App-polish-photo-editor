package com.namelox.photo.editor.model;

import com.namelox.photo.editor.module.Module;

/**
 * Represents a featured effect, magic studio tool, or pro editor tool displayed on the home screen.
 */
public class HomeFeatureItem {

    public static final String CAT_ALL = "ALL";
    public static final String CAT_ENHANCE = "ENHANCE";
    public static final String CAT_TRANSFORM = "TRANSFORM";
    public static final String CAT_CREATIVE = "CREATIVE";

    public final String title;
    public final String subtitle;
    public final String badge;
    public final int iconRes;
    public final int startColor;
    public final int endColor;
    public final Module targetModule;
    public final String category;

    public HomeFeatureItem(
            String title,
            String subtitle,
            String badge,
            int iconRes,
            int startColor,
            int endColor,
            Module targetModule,
            String category
    ) {
        this.title = title;
        this.subtitle = subtitle;
        this.badge = badge;
        this.iconRes = iconRes;
        this.startColor = startColor;
        this.endColor = endColor;
        this.targetModule = targetModule;
        this.category = category;
    }
}
