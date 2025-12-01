package com.example.friendzy.adapters;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.models.Message;
import com.google.firebase.auth.FirebaseAuth;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MessageViewHolder> {
    
    private List<Message> messages;
    private String currentUserId;
    
    public MessageAdapter(List<Message> messages) {
        this.messages = messages;
        this.currentUserId = FirebaseAuth.getInstance().getCurrentUser() != null ?
                FirebaseAuth.getInstance().getCurrentUser().getUid() : null;
    }
    
    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message, parent, false);
        return new MessageViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        Message message = messages.get(position);
        boolean isSentByMe = message.getSenderId() != null && 
                message.getSenderId().equals(currentUserId);
        holder.bind(message, isSentByMe);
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
    
    static class MessageViewHolder extends RecyclerView.ViewHolder {
        private LinearLayout messageContainer;
        private View messageBubble;
        private TextView tvMessage, tvTime;
        
        public MessageViewHolder(@NonNull View itemView) {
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
            }
            
            // Set time
            if (message.getCreatedAt() != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
                tvTime.setText(sdf.format(message.getCreatedAt().toDate()));
            }
            
            // Style based on sender
            if (isSentByMe) {
                // Sent by current user - align right, blue background
                messageContainer.setGravity(Gravity.END);
                messageBubble.setBackgroundResource(R.drawable.bg_message_sent);
                tvMessage.setTextColor(itemView.getContext().getColor(android.R.color.white));
                tvTime.setTextColor(itemView.getContext().getColor(android.R.color.white));
            } else {
                // Received message - align left, gray background
                messageContainer.setGravity(Gravity.START);
                messageBubble.setBackgroundResource(R.drawable.bg_message_received);
                tvMessage.setTextColor(itemView.getContext().getColor(R.color.text_primary));
                tvTime.setTextColor(itemView.getContext().getColor(R.color.text_secondary));
            }
        }
    }
}
