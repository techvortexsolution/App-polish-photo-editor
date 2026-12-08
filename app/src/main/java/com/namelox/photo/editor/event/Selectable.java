package com.namelox.photo.editor.event;

import com.namelox.photo.editor.entity.Photo;

public interface Selectable {

    int getSelectedItemCount();

    boolean isSelected(Photo photo);

}
