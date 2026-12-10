package com.namelox.photo.editor.adapters;

import android.graphics.drawable.GradientDrawable;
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

import java.util.List;

/**
 * Horizontal strip adapter for all Magic & AI effect modes in the app.
 */
public class HomeEffectAdapter extends RecyclerView.Adapter<HomeEffectAdapter.ViewHolder> {

    public interface OnEffectClickListener {
        void onEffectClicked(HomeFeatureItem item);
    }

    private final List<HomeFeatureItem> items;
    private final OnEffectClickListener listener;

    public HomeEffectAdapter(List<HomeFeatureItem> items, OnEffectClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_home_effect, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HomeFeatureItem item = items.get(position);
        holder.textTitle.setText(item.title);
        holder.textTag.setText(item.subtitle);
        holder.imageIcon.setImageResource(item.iconRes);

        GradientDrawable orbBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{item.startColor, item.endColor}
        );
        orbBg.setShape(GradientDrawable.OVAL);
        holder.iconOrb.setBackground(orbBg);

        holder.root.setOnClickListener(v -> listener.onEffectClicked(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final LinearLayout root;
        final FrameLayout iconOrb;
        final ImageView imageIcon;
        final TextView textTitle;
        final TextView textTag;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.effectCardRoot);
            iconOrb = itemView.findViewById(R.id.effectIconOrb);
            imageIcon = itemView.findViewById(R.id.imageEffectIcon);
            textTitle = itemView.findViewById(R.id.textEffectTitle);
            textTag = itemView.findViewById(R.id.textEffectTag);
            HomeAnimUtils.attachSpringTouch(root);
        }
    }
}
