package com.example.friendzy.ui.notifications;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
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
import com.example.friendzy.ui.profile.ProfileActivity;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.ArrayList;
import java.util.List;

public class NotificationsFragment extends Fragment implements NotificationAdapter.OnNotificationClickListener {
    private static final String TAG = "NotificationsFragment";
    
    private RecyclerView rvNotifications;
    private SwipeRefreshLayout swipeRefreshLayout;
    private ProgressBar progressBar;
    private View emptyStateLayout;
    private TextView tvEmptyMessage;
    
    private NotificationRepository notificationRepository;
    private NotificationAdapter notificationAdapter;
    private List<Notification> notifications;
    private ListenerRegistration notificationsListener;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notifications, container, false);
        
        notificationRepository = new NotificationRepository();
        notifications = new ArrayList<>();
        
        initViews(view);
        setupRecyclerView();
        setupSwipeRefresh();
        loadNotifications();
        
        return view;
    }
    
    private void initViews(View view) {
        rvNotifications = view.findViewById(R.id.rvNotifications);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout);
        progressBar = view.findViewById(R.id.progressBar);
        emptyStateLayout = view.findViewById(R.id.emptyStateLayout);
        tvEmptyMessage = view.findViewById(R.id.tvEmptyMessage);
    }
    
    private void setupRecyclerView() {
        notificationAdapter = new NotificationAdapter(notifications, this);
        rvNotifications.setLayoutManager(new LinearLayoutManager(getContext()));
        rvNotifications.setAdapter(notificationAdapter);
    }
    
    private void setupSwipeRefresh() {
        swipeRefreshLayout.setOnRefreshListener(this::loadNotifications);
    }
    
    private void loadNotifications() {
        showLoading();
        
        // Setup real-time listener
        notificationsListener = notificationRepository.listenToNotifications(
            new NotificationRepository.OnNotificationsUpdateListener() {
                @Override
                public void onNotificationsUpdated(List<Notification> updatedNotifications) {
                    hideLoading();
                    notifications.clear();
                    notifications.addAll(updatedNotifications);
                    notificationAdapter.notifyDataSetChanged();
                    
                    if (notifications.isEmpty()) {
                        showEmptyState();
                        tvEmptyMessage.setText(R.string.notifications_empty);
                    } else {
                        hideEmptyState();
                    }
                }
                
                @Override
                public void onError(String error) {
                    hideLoading();
                    Log.e(TAG, "Error loading notifications: " + error);
                    showEmptyState();
                    tvEmptyMessage.setText(R.string.notifications_failed_load);
                }
            }
        );
    }
    
    private void showLoading() {
        if (notifications.isEmpty()) {
            progressBar.setVisibility(View.VISIBLE);
        }
        swipeRefreshLayout.setRefreshing(false);
    }
    
    private void hideLoading() {
        progressBar.setVisibility(View.GONE);
        swipeRefreshLayout.setRefreshing(false);
    }
    
    private void showEmptyState() {
        emptyStateLayout.setVisibility(View.VISIBLE);
        rvNotifications.setVisibility(View.GONE);
    }
    
    private void hideEmptyState() {
        emptyStateLayout.setVisibility(View.GONE);
        rvNotifications.setVisibility(View.VISIBLE);
    }
    
    @Override
    public void onNotificationClick(Notification notification) {
        // Mark as read
        notificationRepository.markAsRead(notification.getNotificationId());
        
        // Handle click based on notification type
        if (notification.getType() == Notification.NotificationType.MESSAGE) {
            // Open chat
            Intent intent = ChatActivity.createIntent(
                getContext(),
                notification.getFromUserId(),
                notification.getFromUserName()
            );
            startActivity(intent);
        } else if (notification.getType() == Notification.NotificationType.FOLLOW) {
            // Open profile
            Intent intent = new Intent(getContext(), ProfileActivity.class);
            intent.putExtra("userId", notification.getFromUserId());
            startActivity(intent);
        } else if (notification.getType() == Notification.NotificationType.LIKE ||
                   notification.getType() == Notification.NotificationType.COMMENT ||
                   notification.getType() == Notification.NotificationType.REPLY) {
            // Open post detail
            String postId = notification.getReferenceId();
            Log.d(TAG, "Opening post detail for notification type: " + notification.getType() + ", postId: " + postId);
            
            if (postId != null && !postId.isEmpty()) {
                Intent intent = new Intent(getContext(), com.example.friendzy.ui.post.PostDetailActivity.class);
                intent.putExtra("post_id", postId);  // PostDetailActivity expects "post_id"
                startActivity(intent);
            } else {
                Log.e(TAG, "PostId is null or empty for notification: " + notification.getNotificationId());
                Toast.makeText(getContext(), R.string.post_not_found, Toast.LENGTH_SHORT).show();
            }
        } else if (notification.getType() == Notification.NotificationType.MENTION) {
            // Open post detail (mention in comment)
            String postId = notification.getReferenceId();
            Log.d(TAG, "Opening post detail for mention, postId: " + postId);
            
            if (postId != null && !postId.isEmpty()) {
                Intent intent = new Intent(getContext(), com.example.friendzy.ui.post.PostDetailActivity.class);
                intent.putExtra("post_id", postId);  // PostDetailActivity expects "post_id"
                startActivity(intent);
            } else {
                Log.e(TAG, "PostId is null or empty for mention notification: " + notification.getNotificationId());
                Toast.makeText(getContext(), R.string.post_not_found, Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (notificationsListener != null) {
            notificationsListener.remove();
        }
    }
}

