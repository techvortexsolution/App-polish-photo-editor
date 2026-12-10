package com.namelox.photo.editor.adapters;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.namelox.photo.editor.R;
import com.namelox.photo.editor.model.HomeFeatureItem;
import com.namelox.photo.editor.utils.HomeAnimUtils;

import java.util.List;

/**
 * Horizontal peek-carousel adapter showcasing signature creative modes on the home screen.
 */
public class HomeSpotlightAdapter extends RecyclerView.Adapter<HomeSpotlightAdapter.ViewHolder> {

    public interface OnSpotlightClickListener {
        void onSpotlightClicked(HomeFeatureItem item);
    }

    private final List<HomeFeatureItem> items;
    private final OnSpotlightClickListener listener;

    public HomeSpotlightAdapter(List<HomeFeatureItem> items, OnSpotlightClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_home_spotlight, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HomeFeatureItem item = items.get(position);
        holder.textTitle.setText(item.title);
        holder.textSubtitle.setText(item.subtitle);
        holder.textBadge.setText(item.badge);
        holder.imageIcon.setImageResource(item.iconRes);

        GradientDrawable cardBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{item.startColor, item.endColor}
        );
        float radiusPx = holder.itemView.getResources().getDisplayMetrics().density * 22f;
        cardBg.setCornerRadius(radiusPx);
        cardBg.setStroke((int) (holder.itemView.getResources().getDisplayMetrics().density), 0x38FFFFFF);
        holder.root.setBackground(cardBg);

        holder.root.setOnClickListener(v -> listener.onSpotlightClicked(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final RelativeLayout root;
        final TextView textBadge;
        final TextView textTitle;
        final TextView textSubtitle;
        final ImageView imageIcon;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.spotlightCardRoot);
            textBadge = itemView.findViewById(R.id.textSpotlightBadge);
            textTitle = itemView.findViewById(R.id.textSpotlightTitle);
            textSubtitle = itemView.findViewById(R.id.textSpotlightSubtitle);
            imageIcon = itemView.findViewById(R.id.imageSpotlightIcon);
            HomeAnimUtils.attachSpringTouch(root);
        }
    }
}
