package com.example.friendzy.ui.profile;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class ProfilePostsAdapter extends FragmentStateAdapter {
    
    private String userId;
    private boolean isOwnProfile;
    
    public ProfilePostsAdapter(@NonNull FragmentActivity fragmentActivity, String userId, boolean isOwnProfile) {
        super(fragmentActivity);
        this.userId = userId;
        this.isOwnProfile = isOwnProfile;
    }
    
    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (isOwnProfile) {
            // Own profile: 3 tabs (All, Photos, Saved)
            switch (position) {
                case 0:
                    return AllPostsFragment.newInstance(userId);
                case 1:
                    return PhotosFragment.newInstance(userId);
                case 2:
                    return SavedPostsFragment.newInstance(userId);
                default:
                    return AllPostsFragment.newInstance(userId);
            }
        } else {
            // Other profile: 2 tabs (All, Photos)
            switch (position) {
                case 0:
                    return AllPostsFragment.newInstance(userId);
                case 1:
                    return PhotosFragment.newInstance(userId);
                default:
                    return AllPostsFragment.newInstance(userId);
            }
        }
    }
    
    @Override
    public int getItemCount() {
        // Show 3 tabs for own profile, 2 tabs for others
        return isOwnProfile ? 3 : 2;
    }
    
    public boolean isOwnProfile() {
        return isOwnProfile;
    }
}

