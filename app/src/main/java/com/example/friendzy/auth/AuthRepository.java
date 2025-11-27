package com.example.friendzy.auth;

import android.util.Log;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.AuthCredential;

public class AuthRepository {
    private static final String TAG = "AuthRepository";
    private final FirebaseAuth firebaseAuth;
    
    public AuthRepository() {
        this.firebaseAuth = FirebaseAuth.getInstance();
    }
    
    /**
     * Đăng ký với Email/Password
     */
    public Task<AuthResult> registerWithEmail(String email, String password) {
        return firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Registration successful");
                    } else {
                        Log.e(TAG, "Registration failed", task.getException());
                    }
                });
    }
    
    /**
     * Đăng nhập với Email/Password
     */
    public Task<AuthResult> loginWithEmail(String email, String password) {
        return firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Login successful");
                    } else {
                        Log.e(TAG, "Login failed", task.getException());
                    }
                });
    }
    
    /**
     * Đăng nhập với Google
     */
    public Task<AuthResult> signInWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        return firebaseAuth.signInWithCredential(credential)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Google sign in successful");
                    } else {
                        Log.e(TAG, "Google sign in failed", task.getException());
                    }
                });
    }
    
    /**
     * Đăng xuất
     */
    public void signOut() {
        firebaseAuth.signOut();
        Log.d(TAG, "User signed out");
    }
    
    /**
     * Lấy user hiện tại
     */
    public FirebaseUser getCurrentUser() {
        return firebaseAuth.getCurrentUser();
    }
    
    /**
     * Kiểm tra user đã đăng nhập chưa
     */
    public boolean isUserLoggedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }
    
    /**
     * Gửi email reset password
     */
    public Task<Void> sendPasswordResetEmail(String email) {
        return firebaseAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Password reset email sent");
                    } else {
                        Log.e(TAG, "Failed to send password reset email", task.getException());
                    }
                });
    }
}
