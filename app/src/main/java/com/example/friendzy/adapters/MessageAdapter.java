package com.example.friendzy.adapters;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.models.Message;
import com.google.firebase.auth.FirebaseAuth;
import com.squareup.picasso.Picasso;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    
    private static final int VIEW_TYPE_TEXT = 1;
    private static final int VIEW_TYPE_IMAGE = 2;
    private static final int VIEW_TYPE_VIDEO = 3;
    
    private List<Message> messages;
    private String currentUserId;
    private OnMessageClickListener listener;
    
    public MessageAdapter(List<Message> messages) {
        this.messages = messages;
        this.currentUserId = FirebaseAuth.getInstance().getCurrentUser() != null ?
                FirebaseAuth.getInstance().getCurrentUser().getUid() : null;
    }
    
    public void setOnMessageClickListener(OnMessageClickListener listener) {
        this.listener = listener;
    }
    
    @Override
    public int getItemViewType(int position) {
        Message message = messages.get(position);
        if (message.getType() == Message.MessageType.IMAGE) {
            return VIEW_TYPE_IMAGE;
        } else if (message.getType() == Message.MessageType.VIDEO) {
            return VIEW_TYPE_VIDEO;
        } else {
            return VIEW_TYPE_TEXT;
        }
    }
    
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_IMAGE || viewType == VIEW_TYPE_VIDEO) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_message_media, parent, false);
            return new MediaMessageViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_message, parent, false);
            return new TextMessageViewHolder(view);
        }
    }
    
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message message = messages.get(position);
        boolean isSentByMe = message.getSenderId() != null && 
                message.getSenderId().equals(currentUserId);
        
        if (holder instanceof TextMessageViewHolder) {
            ((TextMessageViewHolder) holder).bind(message, isSentByMe);
        } else if (holder instanceof MediaMessageViewHolder) {
            ((MediaMessageViewHolder) holder).bind(message, isSentByMe, listener);
        }
    }
    
    @Override
    public int getItemCount() {
        return messages != null ? messages.size() : 0;
    }
    
    public void updateMessages(List<Message> newMessages) {
        this.messages = newMessages;
        notifyDataSetChanged();
    }
    
    public void addMessage(Message message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }
    
    // Text Message ViewHolder
    static class TextMessageViewHolder extends RecyclerView.ViewHolder {
        private LinearLayout messageContainer;
        private View messageBubble;
        private TextView tvMessage, tvTime;
        
        public TextMessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageContainer = itemView.findViewById(R.id.messageContainer);
            messageBubble = itemView.findViewById(R.id.messageBubble);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
        }
        
        public void bind(Message message, boolean isSentByMe) {
            // Set message text
            if (message.getText() != null && !message.getText().isEmpty()) {
                tvMessage.setText(message.getText());
                tvMessage.setVisibility(View.VISIBLE);
            } else {
                tvMessage.setVisibility(View.GONE);
            }
            
            // Set time
            if (message.getCreatedAt() != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
                tvTime.setText(sdf.format(message.getCreatedAt().toDate()));
            }
            
            // Style based on sender
            if (isSentByMe) {
                messageContainer.setGravity(Gravity.END);
                messageBubble.setBackgroundResource(R.drawable.bg_message_sent);
                tvMessage.setTextColor(itemView.getContext().getColor(android.R.color.white));
                tvTime.setTextColor(itemView.getContext().getColor(android.R.color.white));
            } else {
                messageContainer.setGravity(Gravity.START);
                messageBubble.setBackgroundResource(R.drawable.bg_message_received);
                tvMessage.setTextColor(itemView.getContext().getColor(R.color.text_primary));
                tvTime.setTextColor(itemView.getContext().getColor(R.color.text_secondary));
            }
        }
    }
    
    // Media Message ViewHolder (Image/Video)
    static class MediaMessageViewHolder extends RecyclerView.ViewHolder {
        private LinearLayout messageContainer;
        private View messageBubble;
        private ImageView ivMedia, ivPlayButton;
        private TextView tvTime;
        
        public MediaMessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageContainer = itemView.findViewById(R.id.messageContainer);
            messageBubble = itemView.findViewById(R.id.messageBubble);
            ivMedia = itemView.findViewById(R.id.ivMedia);
            ivPlayButton = itemView.findViewById(R.id.ivPlayButton);
            tvTime = itemView.findViewById(R.id.tvTime);
        }
        
        public void bind(Message message, boolean isSentByMe, OnMessageClickListener listener) {
            // Set time
            if (message.getCreatedAt() != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
                tvTime.setText(sdf.format(message.getCreatedAt().toDate()));
            }
            
            // Style based on sender
            if (isSentByMe) {
                messageContainer.setGravity(Gravity.END);
                messageBubble.setBackgroundResource(R.drawable.bg_message_sent);
                tvTime.setTextColor(itemView.getContext().getColor(android.R.color.white));
            } else {
                messageContainer.setGravity(Gravity.START);
                messageBubble.setBackgroundResource(R.drawable.bg_message_received);
                tvTime.setTextColor(itemView.getContext().getColor(R.color.text_secondary));
            }
            
            // Load media
            if (message.getType() == Message.MessageType.IMAGE) {
                ivPlayButton.setVisibility(View.GONE);
                if (message.getImageUrl() != null && !message.getImageUrl().isEmpty()) {
                    Picasso.get()
                            .load(message.getImageUrl())
                            .placeholder(R.drawable.placeholder_image)
                            .error(R.drawable.placeholder_image)
                            .into(ivMedia);
                    
                    // Make image clickable to view full screen
                    ivMedia.setOnClickListener(v -> {
                        if (listener != null) {
                            listener.onImageClick(message.getImageUrl());
                        }
                    });
                    
                    // Make image view focusable and clickable
                    ivMedia.setFocusable(true);
                    ivMedia.setClickable(true);
                }
            } else if (message.getType() == Message.MessageType.VIDEO) {
                ivPlayButton.setVisibility(View.VISIBLE);
                if (message.getVideoUrl() != null && !message.getVideoUrl().isEmpty()) {
                    // Load video thumbnail placeholder
                    // Note: For better video thumbnails, consider using Glide library
                    // which can extract thumbnails from video URLs
                    try {
                        Picasso.get()
                                .load(R.drawable.placeholder_video)
                                .placeholder(R.drawable.placeholder_video)
                                .error(R.drawable.placeholder_video)
                                .into(ivMedia);
                    } catch (Exception e) {
                        // Fallback if placeholder doesn't exist
                        ivMedia.setImageResource(android.R.drawable.ic_media_play);
                    }
                    
                    // Make entire media container clickable
                    ivMedia.setOnClickListener(v -> {
                        if (listener != null) {
                            listener.onVideoClick(message.getVideoUrl());
                        }
                    });
                    
                    // Also make play button clickable
                    ivPlayButton.setOnClickListener(v -> {
                        if (listener != null) {
                            listener.onVideoClick(message.getVideoUrl());
                        }
                    });
                } else {
                    ivPlayButton.setVisibility(View.GONE);
                }
            }
        }
    }
    
    // Click listener interface
    public interface OnMessageClickListener {
        void onImageClick(String imageUrl);
        void onVideoClick(String videoUrl);
    }
}
