package com.namelox.photo.editor.adapters;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.namelox.photo.editor.R;
import com.namelox.photo.editor.model.HomeFeatureItem;
import com.namelox.photo.editor.utils.HomeAnimUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Filterable grid adapter for core Pro Editing Tools on the home screen.
 */
public class HomeToolAdapter extends RecyclerView.Adapter<HomeToolAdapter.ViewHolder> {

    public interface OnToolClickListener {
        void onToolClicked(HomeFeatureItem item);
    }

    private final List<HomeFeatureItem> allItems;
    private final List<HomeFeatureItem> visibleItems = new ArrayList<>();
    private final OnToolClickListener listener;

    public HomeToolAdapter(List<HomeFeatureItem> items, OnToolClickListener listener) {
        this.allItems = items;
        this.visibleItems.addAll(items);
        this.listener = listener;
    }

    /**
     * Filters the displayed tools by category and notifies the adapter.
     */
    public void filterByCategory(String category) {
        visibleItems.clear();
        if (HomeFeatureItem.CAT_ALL.equals(category)) {
            visibleItems.addAll(allItems);
        } else {
            for (HomeFeatureItem item : allItems) {
                if (category.equals(item.category)) {
                    visibleItems.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_home_tool, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HomeFeatureItem item = visibleItems.get(position);
        holder.textName.setText(item.title);
        holder.imageIcon.setImageResource(item.iconRes);
        holder.imageIcon.setImageTintList(ColorStateList.valueOf(item.startColor));
        holder.root.setOnClickListener(v -> listener.onToolClicked(item));
    }

    @Override
    public int getItemCount() {
        return visibleItems.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final LinearLayout root;
        final FrameLayout iconWrap;
        final ImageView imageIcon;
        final TextView textName;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.toolCardRoot);
            iconWrap = itemView.findViewById(R.id.toolIconWrap);
            imageIcon = itemView.findViewById(R.id.imageToolIcon);
            textName = itemView.findViewById(R.id.textToolName);
            HomeAnimUtils.attachSpringTouch(root);
        }
    }
}
