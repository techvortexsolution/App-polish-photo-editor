package com.namelox.photo.editor.event;

import com.namelox.photo.editor.entity.Photo;

public interface OnItemCheckListener {
    boolean onItemCheck(int i, Photo photo, int i2);
}
