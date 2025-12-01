package com.example.friendzy.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.models.Conversation;
import com.squareup.picasso.Picasso;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ConversationViewHolder> {
    
    private List<Conversation> conversations;
    private OnConversationClickListener listener;
    
    public interface OnConversationClickListener {
        void onConversationClick(Conversation conversation);
    }
    
    public ConversationAdapter(List<Conversation> conversations, OnConversationClickListener listener) {
        this.conversations = conversations;
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public ConversationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_conversation, parent, false);
        return new ConversationViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull ConversationViewHolder holder, int position) {
        Conversation conversation = conversations.get(position);
        holder.bind(conversation);
    }
    
    @Override
    public int getItemCount() {
        return conversations != null ? conversations.size() : 0;
    }
    
    public void updateConversations(List<Conversation> newConversations) {
        this.conversations = newConversations;
        notifyDataSetChanged();
    }
    
    class ConversationViewHolder extends RecyclerView.ViewHolder {
        private ImageView ivAvatar, ivOnlineIndicator;
        private TextView tvUsername, tvLastMessage, tvTime, tvUnreadBadge;
        
        public ConversationViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            ivOnlineIndicator = itemView.findViewById(R.id.ivOnlineIndicator);
            tvUsername = itemView.findViewById(R.id.tvUsername);
            tvLastMessage = itemView.findViewById(R.id.tvLastMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvUnreadBadge = itemView.findViewById(R.id.tvUnreadBadge);
        }
        
        public void bind(Conversation conversation) {
            // Set username
            tvUsername.setText(conversation.getOtherUserName() != null ? 
                    conversation.getOtherUserName() : "Unknown");
            
            // Load avatar
            if (conversation.getOtherUserAvatarUrl() != null && 
                    !conversation.getOtherUserAvatarUrl().isEmpty()) {
                Picasso.get()
                        .load(conversation.getOtherUserAvatarUrl())
                        .placeholder(R.drawable.ic_launcher_foreground)
                        .error(R.drawable.ic_launcher_foreground)
                        .into(ivAvatar);
            } else {
                ivAvatar.setImageResource(R.drawable.ic_launcher_foreground);
            }
            
            // Show online indicator
            if (conversation.isOnline()) {
                ivOnlineIndicator.setVisibility(View.VISIBLE);
            } else {
                ivOnlineIndicator.setVisibility(View.GONE);
            }
            
            // Set last message
            if (conversation.getLastMessage() != null && !conversation.getLastMessage().isEmpty()) {
                tvLastMessage.setText(conversation.getLastMessage());
            } else {
                tvLastMessage.setText("Start a conversation");
            }
            
            // Set time
            if (conversation.getLastMessageTime() != null) {
                tvTime.setText(getTimeAgo(conversation.getLastMessageTime().toDate()));
            } else {
                tvTime.setText("");
            }
            
            // Show unread badge
            if (conversation.getUnreadCount() > 0) {
                tvUnreadBadge.setVisibility(View.VISIBLE);
                tvUnreadBadge.setText(String.valueOf(conversation.getUnreadCount()));
            } else {
                tvUnreadBadge.setVisibility(View.GONE);
            }
            
            // Set click listener
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onConversationClick(conversation);
                }
            });
        }
        
        private String getTimeAgo(Date date) {
            long now = System.currentTimeMillis();
            long diff = now - date.getTime();
            
            long seconds = diff / 1000;
            long minutes = seconds / 60;
            long hours = minutes / 60;
            long days = hours / 24;
            
            if (seconds < 60) {
                return "now";
            } else if (minutes < 60) {
                return minutes + "m";
            } else if (hours < 24) {
                return hours + "h";
            } else if (days < 7) {
                return days + "d";
            } else {
                SimpleDateFormat sdf = new SimpleDateFormat("MMM dd", Locale.getDefault());
                return sdf.format(date);
            }
        }
    }
}
