package com.namelox.photo.editor.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.makeramen.roundedimageview.RoundedImageView;
import com.namelox.photo.editor.R;
import com.namelox.photo.editor.utils.HomeAnimUtils;

import java.util.List;

/**
 * Horizontal thumbnail strip of recent device photos for 1-tap launch into the editor.
 */
public class HomeRecentAdapter extends RecyclerView.Adapter<HomeRecentAdapter.ViewHolder> {

    public interface OnRecentPhotoClickListener {
        void onRecentPhotoClicked(String imagePath);
    }

    private final List<String> imagePaths;
    private final OnRecentPhotoClickListener listener;

    public HomeRecentAdapter(List<String> imagePaths, OnRecentPhotoClickListener listener) {
        this.imagePaths = imagePaths;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_home_recent, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String path = imagePaths.get(position);
        Glide.with(holder.imageThumb.getContext())
                .load("file:///" + path)
                .centerCrop()
                .into(holder.imageThumb);
        holder.root.setOnClickListener(v -> listener.onRecentPhotoClicked(path));
    }

    @Override
    public int getItemCount() {
        return imagePaths.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final FrameLayout root;
        final RoundedImageView imageThumb;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.recentCardRoot);
            imageThumb = itemView.findViewById(R.id.imageRecentThumb);
            HomeAnimUtils.attachSpringTouch(root);
        }
    }
}
