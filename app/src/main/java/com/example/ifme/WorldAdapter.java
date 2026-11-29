package com.example.ifme;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class WorldAdapter extends RecyclerView.Adapter<WorldAdapter.ViewHolder> {

    public interface OnWorldClickListener {
        void onWorldClick(WorldItem item);
    }

    private final List<WorldItem> items = new ArrayList<>();
    private OnWorldClickListener clickListener;

    public void setOnWorldClickListener(OnWorldClickListener listener) {
        clickListener = listener;
    }

    public void setItems(List<WorldItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_world_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        WorldItem item = items.get(position);
        Context context = holder.itemView.getContext();
        int blue = ContextCompat.getColor(context, R.color.primary_blue);

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onWorldClick(item);
        });

        holder.tvTitle.setText(item.getTitle());
        holder.tvDate.setText(item.getDate());
        holder.tvSubtitle.setText(item.getSubtitle());

        SpannableStringBuilder nodeText = new SpannableStringBuilder("노드 수 · ");
        append(nodeText, item.getNodeCount() + "개", blue);
        holder.tvNodeCount.setText(nodeText);

        SpannableStringBuilder durationText = new SpannableStringBuilder();
        if (item.isFinished()) {
            append(durationText, item.getMonths() + "개월 동안", blue);
            durationText.append(" 진행됨");
        } else {
            append(durationText, item.getMonths() + "개월째", blue);
            durationText.append(" 이어가는 중");
        }
        holder.tvDuration.setText(durationText);
    }

    private void append(SpannableStringBuilder builder, String text, int color) {
        int start = builder.length();
        builder.append(text);
        builder.setSpan(new ForegroundColorSpan(color), start, builder.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle;
        final TextView tvDate;
        final TextView tvSubtitle;
        final TextView tvNodeCount;
        final TextView tvDuration;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvDate = itemView.findViewById(R.id.tv_date);
            tvSubtitle = itemView.findViewById(R.id.tv_subtitle);
            tvNodeCount = itemView.findViewById(R.id.tv_node_count);
            tvDuration = itemView.findViewById(R.id.tv_duration);
        }
    }
}