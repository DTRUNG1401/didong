package com.example.friendzy.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.friendzy.R;

public class ProfileFragment extends Fragment {
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        
        // This fragment is not used - ProfileActivity is opened directly from MainActivity
        // This is just a placeholder
        TextView tvPlaceholder = view.findViewById(R.id.tvPlaceholder);
        if (tvPlaceholder != null) {
            tvPlaceholder.setText(getString(R.string.profile_redirecting));
        }
        
        return view;
    }
}

