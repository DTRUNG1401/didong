package com.example.friendzy.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.models.Notification;
import com.squareup.picasso.Picasso;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {
    
    private List<Notification> notifications;
    private OnNotificationClickListener listener;
    
    public interface OnNotificationClickListener {
        void onNotificationClick(Notification notification);
    }
    
    public NotificationAdapter(List<Notification> notifications, OnNotificationClickListener listener) {
        this.notifications = notifications;
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        Notification notification = notifications.get(position);
        holder.bind(notification);
    }
    
    @Override
    public int getItemCount() {
        return notifications != null ? notifications.size() : 0;
    }
    
    class NotificationViewHolder extends RecyclerView.ViewHolder {
        private ImageView ivAvatar;
        private TextView tvTitle, tvMessage, tvTime;
        private View unreadIndicator;
        
        public NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
            unreadIndicator = itemView.findViewById(R.id.unreadIndicator);
        }
        
        public void bind(Notification notification) {
            // Set title based on notification type
            String title = "";
            String fromUserName = notification.getFromUserName() != null ? notification.getFromUserName() : "";
            
            if (notification.getType() == Notification.NotificationType.MESSAGE) {
                title = itemView.getContext().getString(R.string.notification_new_message, fromUserName);
            } else if (notification.getType() == Notification.NotificationType.FOLLOW) {
                title = itemView.getContext().getString(R.string.notification_started_following, fromUserName);
            } else if (notification.getType() == Notification.NotificationType.LIKE) {
                title = itemView.getContext().getString(R.string.notification_liked_post, fromUserName);
            } else if (notification.getType() == Notification.NotificationType.COMMENT) {
                title = itemView.getContext().getString(R.string.notification_commented_post, fromUserName);
            } else if (notification.getType() == Notification.NotificationType.REPLY) {
                title = itemView.getContext().getString(R.string.notification_replied_comment, fromUserName);
            } else if (notification.getType() == Notification.NotificationType.MENTION) {
                title = itemView.getContext().getString(R.string.notification_mentioned_you, fromUserName);
            } else {
                // Fallback to notification title
                title = notification.getTitle() != null ? notification.getTitle() : "";
            }
            tvTitle.setText(title);
            
            // Set message (hide if empty)
            String message = notification.getMessage() != null ? notification.getMessage() : "";
            if (message.isEmpty()) {
                tvMessage.setVisibility(View.GONE);
            } else {
                tvMessage.setVisibility(View.VISIBLE);
                tvMessage.setText(message);
            }
            
            // Load avatar
            if (notification.getFromUserAvatarUrl() != null && 
                    !notification.getFromUserAvatarUrl().isEmpty()) {
                Picasso.get()
                        .load(notification.getFromUserAvatarUrl())
                        .placeholder(R.drawable.ic_launcher_foreground)
                        .error(R.drawable.ic_launcher_foreground)
                        .into(ivAvatar);
            } else {
                ivAvatar.setImageResource(R.drawable.ic_launcher_foreground);
            }
            
            // Set time
            if (notification.getCreatedAt() != null) {
                tvTime.setText(getTimeAgo(notification.getCreatedAt().toDate()));
            } else {
                tvTime.setText("");
            }
            
            // Show unread indicator
            if (!notification.isRead()) {
                unreadIndicator.setVisibility(View.VISIBLE);
                itemView.setBackgroundColor(itemView.getContext().getResources()
                        .getColor(R.color.notification_unread_bg, null));
            } else {
                unreadIndicator.setVisibility(View.GONE);
                itemView.setBackgroundColor(itemView.getContext().getResources()
                        .getColor(android.R.color.white, null));
            }
            
            // Set click listener
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onNotificationClick(notification);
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
                return minutes + "m ago";
            } else if (hours < 24) {
                return hours + "h ago";
            } else if (days < 7) {
                return days + "d ago";
            } else {
                SimpleDateFormat sdf = new SimpleDateFormat("MMM dd", Locale.getDefault());
                return sdf.format(date);
            }
        }
    }
}
