# Hướng dẫn tích hợp Notifications vào NotificationsFragment

## Tổng quan

NotificationRepository đã được tạo và sẵn sàng sử dụng. Bạn cần tích hợp vào NotificationsFragment để hiển thị danh sách notifications.

## Các bước thực hiện

### 1. Tạo Notification Adapter

Tạo file `app/src/main/java/com/example/friendzy/adapters/NotificationAdapter.java`:

```java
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
import java.util.ArrayList;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {
    
    private List<Notification> notifications;
    private OnNotificationClickListener listener;
    
    public interface OnNotificationClickListener {
        void onNotificationClick(Notification notification);
    }
    
    public NotificationAdapter(OnNotificationClickListener listener) {
        this.notifications = new ArrayList<>();
        this.listener = listener;
    }
    
    public void setNotifications(List<Notification> notifications) {
        this.notifications = notifications;
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Notification notification = notifications.get(position);
        holder.bind(notification, listener);
    }
    
    @Override
    public int getItemCount() {
        return notifications.size();
    }
    
    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivAvatar;
        TextView tvTitle;
        TextView tvMessage;
        TextView tvTime;
        View unreadIndicator;
        
        ViewHolder(View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
            unreadIndicator = itemView.findViewById(R.id.unreadIndicator);
        }
        
        void bind(Notification notification, OnNotificationClickListener listener) {
            tvTitle.setText(notification.getTitle());
            tvMessage.setText(notification.getMessage());
            
            // Load avatar
            if (notification.getFromUserAvatarUrl() != null && !notification.getFromUserAvatarUrl().isEmpty()) {
                Picasso.get()
                        .load(notification.getFromUserAvatarUrl())
                        .placeholder(R.drawable.ic_avatar_placeholder)
                        .into(ivAvatar);
            }
            
            // Show unread indicator
            unreadIndicator.setVisibility(notification.isRead() ? View.GONE : View.VISIBLE);
            
            // Format time
            tvTime.setText(formatTime(notification.getCreatedAt()));
            
            // Click listener
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onNotificationClick(notification);
                }
            });
        }
        
        private String formatTime(com.google.firebase.Timestamp timestamp) {
            if (timestamp == null) return "";
            
            long now = System.currentTimeMillis();
            long time = timestamp.toDate().getTime();
            long diff = now - time;
            
            long seconds = diff / 1000;
            long minutes = seconds / 60;
            long hours = minutes / 60;
            long days = hours / 24;
            
            if (days > 0) {
                return days + "d ago";
            } else if (hours > 0) {
                return hours + "h ago";
            } else if (minutes > 0) {
                return minutes + "m ago";
            } else {
                return "Just now";
            }
        }
    }
}
```

### 2. Tạo Layout cho Notification Item

Tạo file `app/src/main/res/layout/item_notification.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.cardview.widget.CardView xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_margin="8dp"
    app:cardCornerRadius="8dp"
    app:cardElevation="2dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:padding="12dp">

        <ImageView
            android:id="@+id/ivAvatar"
            android:layout_width="48dp"
            android:layout_height="48dp"
            android:layout_marginEnd="12dp"
            android:contentDescription="@string/user_avatar"
            android:scaleType="centerCrop" />

        <LinearLayout
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:orientation="vertical">

            <TextView
                android:id="@+id/tvTitle"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:textColor="@color/text_primary"
                android:textSize="14sp"
                android:textStyle="bold" />

            <TextView
                android:id="@+id/tvMessage"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="4dp"
                android:textColor="@color/text_secondary"
                android:textSize="12sp" />

            <TextView
                android:id="@+id/tvTime"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="4dp"
                android:textColor="@color/text_hint"
                android:textSize="11sp" />
        </LinearLayout>

        <View
            android:id="@+id/unreadIndicator"
            android:layout_width="8dp"
            android:layout_height="8dp"
            android:layout_gravity="center_vertical"
            android:layout_marginStart="8dp"
            android:background="@drawable/circle_primary"
            android:visibility="gone" />
    </LinearLayout>
</androidx.cardview.widget.CardView>
```

### 3. Tạo drawable cho unread indicator

Tạo file `app/src/main/res/drawable/circle_primary.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="oval">
    <solid android:color="@color/primary" />
</shape>
```

### 4. Cập nhật NotificationsFragment

Cập nhật file `app/src/main/java/com/example/friendzy/ui/notifications/NotificationsFragment.java`:

```java
package com.example.friendzy.ui.notifications;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.example.friendzy.R;
import com.example.friendzy.adapters.NotificationAdapter;
import com.example.friendzy.models.Notification;
import com.example.friendzy.repositories.NotificationRepository;
import com.example.friendzy.ui.chat.ChatActivity;
import com.example.friendzy.ui.post.PostDetailActivity;
import com.example.friendzy.ui.profile.ProfileActivity;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.List;

public class NotificationsFragment extends Fragment {
    
    private RecyclerView rvNotifications;
    private NotificationAdapter adapter;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private SwipeRefreshLayout swipeRefresh;
    private NotificationRepository notificationRepository;
    private ListenerRegistration notificationsListener;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notifications, container, false);
        
        notificationRepository = new NotificationRepository();
        
        initViews(view);
        setupRecyclerView();
        setupSwipeRefresh();
        loadNotifications();
        
        return view;
    }
    
    private void initViews(View view) {
        rvNotifications = view.findViewById(R.id.rvNotifications);
        progressBar = view.findViewById(R.id.progressBar);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
    }
    
    private void setupRecyclerView() {
        adapter = new NotificationAdapter(this::onNotificationClick);
        rvNotifications.setLayoutManager(new LinearLayoutManager(getContext()));
        rvNotifications.setAdapter(adapter);
    }
    
    private void setupSwipeRefresh() {
        swipeRefresh.setOnRefreshListener(this::loadNotifications);
    }
    
    private void loadNotifications() {
        showLoading(true);
        
        // Listen to notifications real-time
        notificationsListener = notificationRepository.listenToNotifications(
                new NotificationRepository.OnNotificationsUpdateListener() {
                    @Override
                    public void onNotificationsUpdated(List<Notification> notifications) {
                        showLoading(false);
                        swipeRefresh.setRefreshing(false);
                        
                        if (notifications.isEmpty()) {
                            showEmpty(true);
                        } else {
                            showEmpty(false);
                            adapter.setNotifications(notifications);
                        }
                    }
                    
                    @Override
                    public void onError(String error) {
                        showLoading(false);
                        swipeRefresh.setRefreshing(false);
                        showEmpty(true);
                    }
                });
    }
    
    private void onNotificationClick(Notification notification) {
        // Mark as read
        notificationRepository.markAsRead(notification.getNotificationId());
        
        // Navigate based on notification type
        switch (notification.getType()) {
            case MESSAGE:
                // Open chat
                Intent chatIntent = new Intent(getContext(), ChatActivity.class);
                chatIntent.putExtra("conversationId", notification.getReferenceId());
                chatIntent.putExtra("otherUserId", notification.getFromUserId());
                chatIntent.putExtra("otherUserName", notification.getFromUserName());
                startActivity(chatIntent);
                break;
                
            case LIKE:
            case COMMENT:
            case REPLY:
                // Open post detail
                Intent postIntent = new Intent(getContext(), PostDetailActivity.class);
                postIntent.putExtra("postId", notification.getReferenceId());
                startActivity(postIntent);
                break;
                
            case FOLLOW:
            case MENTION:
                // Open profile
                Intent profileIntent = new Intent(getContext(), ProfileActivity.class);
                profileIntent.putExtra("userId", notification.getFromUserId());
                startActivity(profileIntent);
                break;
        }
    }
    
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        rvNotifications.setVisibility(show ? View.GONE : View.VISIBLE);
    }
    
    private void showEmpty(boolean show) {
        tvEmpty.setVisibility(show ? View.VISIBLE : View.GONE);
        rvNotifications.setVisibility(show ? View.GONE : View.VISIBLE);
    }
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (notificationsListener != null) {
            notificationsListener.remove();
        }
    }
}
```

### 5. Cập nhật Layout cho NotificationsFragment

Cập nhật file `app/src/main/res/layout/fragment_notifications.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.swiperefreshlayout.widget.SwipeRefreshLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/swipeRefresh"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <FrameLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent">

        <androidx.recyclerview.widget.RecyclerView
            android:id="@+id/rvNotifications"
            android:layout_width="match_parent"
            android:layout_height="match_parent"
            android:clipToPadding="false"
            android:padding="8dp" />

        <TextView
            android:id="@+id/tvEmpty"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="center"
            android:text="@string/no_notifications_yet"
            android:textColor="@color/text_secondary"
            android:textSize="16sp"
            android:visibility="gone" />

        <ProgressBar
            android:id="@+id/progressBar"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="center"
            android:visibility="gone" />
    </FrameLayout>
</androidx.swiperefreshlayout.widget.SwipeRefreshLayout>
```

### 6. Thêm strings

Thêm vào `app/src/main/res/values/strings.xml`:

```xml
<string name="no_notifications_yet">No notifications yet</string>
```

Thêm vào `app/src/main/res/values-vi/strings.xml`:

```xml
<string name="no_notifications_yet">Chưa có thông báo</string>
```

## Kết quả

Sau khi hoàn thành các bước trên:

1. ✅ Notifications sẽ được lưu vào Firestore khi có tin nhắn mới
2. ✅ NotificationsFragment sẽ hiển thị danh sách notifications real-time
3. ✅ Click vào notification sẽ navigate đến màn hình tương ứng
4. ✅ Badge trên icon Chat sẽ hiển thị số tin nhắn chưa đọc
5. ✅ Push notification sẽ hiển thị trên màn hình (sau khi deploy Cloud Functions)

## Lưu ý

- Notifications được lưu vào Firestore collection `notifications`
- Mỗi notification có type để xác định loại (MESSAGE, LIKE, COMMENT, etc.)
- Badge được update real-time dựa trên conversations
- Push notifications cần Cloud Functions để gửi (xem PUSH_NOTIFICATION_SETUP.md)
