package com.namelox.photo.editor.utils;

import com.namelox.photo.editor.polish.grid.PolishLayout;
import com.namelox.photo.editor.layer.slant.SlantLayoutHelper;
import com.namelox.photo.editor.layer.straight.StraightLayoutHelper;

import java.util.ArrayList;
import java.util.List;

public class CollageUtils {

    private CollageUtils() {}

    public static List<PolishLayout> getCollageLayouts(int i) {
        ArrayList arrayList = new ArrayList();
        arrayList.addAll(SlantLayoutHelper.getAllThemeLayout(i));
        arrayList.addAll(StraightLayoutHelper.getAllThemeLayout(i));
        return arrayList;
    }
}
