package com.example.friendzy.ui.settings;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import java.util.List;

public class SettingsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    
    private List<SettingsItem> items;
    private OnItemClickListener listener;
    
    public interface OnItemClickListener {
        void onItemClick(SettingsItem item);
    }
    
    public SettingsAdapter(List<SettingsItem> items, OnItemClickListener listener) {
        this.items = items;
        this.listener = listener;
    }
    
    @Override
    public int getItemViewType(int position) {
        return items.get(position).getType();
    }
    
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        
        if (viewType == SettingsItem.TYPE_HEADER) {
            View view = inflater.inflate(R.layout.item_settings_header, parent, false);
            return new HeaderViewHolder(view);
        } else if (viewType == SettingsItem.TYPE_LOGOUT) {
            View view = inflater.inflate(R.layout.item_settings_logout, parent, false);
            return new LogoutViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.item_settings_item, parent, false);
            return new ItemViewHolder(view);
        }
    }
    
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        SettingsItem item = items.get(position);
        
        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).bind(item);
        } else if (holder instanceof LogoutViewHolder) {
            ((LogoutViewHolder) holder).bind(item, listener);
        } else if (holder instanceof ItemViewHolder) {
            ((ItemViewHolder) holder).bind(item, listener);
        }
    }
    
    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }
    
    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        private TextView tvTitle;
        
        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
        }
        
        public void bind(SettingsItem item) {
            tvTitle.setText(item.getTitle());
        }
    }
    
    static class ItemViewHolder extends RecyclerView.ViewHolder {
        private TextView tvTitle;
        private TextView tvDescription;
        
        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDescription = itemView.findViewById(R.id.tvDescription);
        }
        
        public void bind(SettingsItem item, OnItemClickListener listener) {
            tvTitle.setText(item.getTitle());
            if (item.getDescription() != null && !item.getDescription().isEmpty()) {
                tvDescription.setText(item.getDescription());
                tvDescription.setVisibility(View.VISIBLE);
            } else {
                tvDescription.setVisibility(View.GONE);
            }
            
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(item);
                }
            });
        }
    }
    
    static class LogoutViewHolder extends RecyclerView.ViewHolder {
        private TextView tvTitle;
        
        public LogoutViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
        }
        
        public void bind(SettingsItem item, OnItemClickListener listener) {
            tvTitle.setText(item.getTitle());
            
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(item);
                }
            });
        }
    }
}

