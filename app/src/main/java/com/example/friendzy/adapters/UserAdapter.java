package com.example.friendzy.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.friendzy.R;
import com.example.friendzy.models.User;
import com.example.friendzy.ui.profile.ProfileActivity;
import com.google.android.material.imageview.ShapeableImageView;
import com.squareup.picasso.Picasso;

import java.util.List;

/**
 * Adapter cho danh sách Users (Followers, Following, Suggestions)
 */
public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {
    
    private List<User> users;
    private OnUserInteractionListener listener;
    private boolean showFollowButton;
    private String currentUserId;
    
    public interface OnUserInteractionListener {
        void onUserClick(User user);
        void onFollowClick(User user, int position);
        void onUnfollowClick(User user, int position);
    }
    
    public UserAdapter(List<User> users, OnUserInteractionListener listener, boolean showFollowButton, String currentUserId) {
        this.users = users;
        this.listener = listener;
        this.showFollowButton = showFollowButton;
        this.currentUserId = currentUserId;
    }
    
    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = users.get(position);
        holder.bind(user);
    }
    
    @Override
    public int getItemCount() {
        return users != null ? users.size() : 0;
    }
    
    public void updateUsers(List<User> newUsers) {
        this.users = newUsers;
        notifyDataSetChanged();
    }
    
    public void addUsers(List<User> newUsers) {
        if (users == null) {
            users = newUsers;
            notifyDataSetChanged();
        } else {
            int startPosition = users.size();
            users.addAll(newUsers);
            notifyItemRangeInserted(startPosition, newUsers.size());
        }
    }
    
    public void updateUser(int position, User user) {
        if (position >= 0 && position < users.size()) {
            users.set(position, user);
            notifyItemChanged(position);
        }
    }
    
    public void removeUser(int position) {
        if (position >= 0 && position < users.size()) {
            users.remove(position);
            notifyItemRemoved(position);
        }
    }
    
    class UserViewHolder extends RecyclerView.ViewHolder {
        private ShapeableImageView ivAvatar;
        private TextView tvUsername;
        private TextView tvDisplayName;
        private Button btnFollow;
        
        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            tvUsername = itemView.findViewById(R.id.tvUsername);
            tvDisplayName = itemView.findViewById(R.id.tvDisplayName);
            btnFollow = itemView.findViewById(R.id.btnFollow);
        }
        
        public void bind(User user) {
            // Set username
            tvUsername.setText("@" + user.getUsername());
            
            // Set display name
            tvDisplayName.setText(user.getDisplayName());
            
            // Load avatar
            if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                Picasso.get()
                        .load(user.getAvatarUrl())
                        .placeholder(R.drawable.ic_launcher_foreground)
                        .error(R.drawable.ic_launcher_foreground)
                        .into(ivAvatar);
            } else {
                ivAvatar.setImageResource(R.drawable.ic_launcher_foreground);
            }
            
            // Setup follow button
            if (showFollowButton && currentUserId != null && !currentUserId.equals(user.getUserId())) {
                btnFollow.setVisibility(View.VISIBLE);
                // TODO: Check if following and update button text
                // For now, just show "Follow"
                btnFollow.setText(itemView.getContext().getString(R.string.follow));
                btnFollow.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onFollowClick(user, getAdapterPosition());
                    }
                });
            } else {
                btnFollow.setVisibility(View.GONE);
            }
            
            // Click on user item to open profile
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onUserClick(user);
                }
            });
            
            // Click on avatar to open profile
            ivAvatar.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onUserClick(user);
                }
            });
        }
        
        public void setFollowing(boolean isFollowing) {
            if (btnFollow.getVisibility() == View.VISIBLE) {
                btnFollow.setText(isFollowing 
                        ? itemView.getContext().getString(R.string.unfollow)
                        : itemView.getContext().getString(R.string.follow));
                btnFollow.setOnClickListener(v -> {
                    if (listener != null) {
                        User user = users.get(getAdapterPosition());
                        if (isFollowing) {
                            listener.onUnfollowClick(user, getAdapterPosition());
                        } else {
                            listener.onFollowClick(user, getAdapterPosition());
                        }
                    }
                });
            }
        }
    }
}

