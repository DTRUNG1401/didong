package com.example.friendzy.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.models.SearchHistory;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter cho Search History
 */
public class SearchHistoryAdapter extends RecyclerView.Adapter<SearchHistoryAdapter.ViewHolder> {
    private List<SearchHistory> historyList;
    private OnItemClickListener listener;
    
    public interface OnItemClickListener {
        void onHistoryClick(SearchHistory history);
        void onDeleteClick(SearchHistory history);
    }
    
    public SearchHistoryAdapter(OnItemClickListener listener) {
        this.historyList = new ArrayList<>();
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_search_history, parent, false);
        return new ViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(historyList.get(position));
    }
    
    @Override
    public int getItemCount() {
        return historyList.size();
    }
    
    public void setHistory(List<SearchHistory> history) {
        this.historyList = history;
        notifyDataSetChanged();
    }
    
    public void clearHistory() {
        this.historyList.clear();
        notifyDataSetChanged();
    }
    
    class ViewHolder extends RecyclerView.ViewHolder {
        ImageView iconImageView;
        TextView queryTextView;
        ImageView deleteButton;
        
        ViewHolder(View itemView) {
            super(itemView);
            iconImageView = itemView.findViewById(R.id.iconImageView);
            queryTextView = itemView.findViewById(R.id.queryTextView);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }
        
        void bind(SearchHistory history) {
            queryTextView.setText(history.getQuery());
            
            // Set icon based on type
            int iconRes = R.drawable.ic_search;
            switch (history.getType()) {
                case "user":
                    iconRes = R.drawable.ic_profile;
                    break;
                case "hashtag":
                    iconRes = R.drawable.ic_hashtag;
                    break;
                case "post":
                    iconRes = R.drawable.ic_image_placeholder;
                    break;
            }
            iconImageView.setImageResource(iconRes);
            
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onHistoryClick(history);
                }
            });
            
            deleteButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteClick(history);
                }
            });
        }
    }
}
