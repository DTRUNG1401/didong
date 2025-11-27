package com.example.friendzy.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.example.friendzy.R;
import com.example.friendzy.auth.AuthRepository;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {
    
    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin, btnGoogleSignIn;
    private View progressBar;
    private AuthRepository authRepository;
    private GoogleSignInClient googleSignInClient;
    private static final int RC_SIGN_IN = 9001;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        
        // Check if user is already logged in
        authRepository = new AuthRepository();
        if (authRepository.isUserLoggedIn()) {
            navigateToMain();
            return;
        }
        
        initViews();
        setupGoogleSignIn();
        setupClickListeners();
    }
    
    private void setupGoogleSignIn() {
        // Configure Google Sign-In
        // NOTE: You need to get your Web Client ID from Firebase Console
        // Go to Firebase Console > Authentication > Sign-in method > Google > Web client ID
        // Replace "YOUR_WEB_CLIENT_ID" with your actual Web Client ID
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken("YOUR_WEB_CLIENT_ID") // TODO: Replace with your Web Client ID from Firebase
                .requestEmail()
                .build();
        
        googleSignInClient = GoogleSignIn.getClient(this, gso);
    }
    
    private void initViews() {
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        progressBar = findViewById(R.id.progressBar);
        
        findViewById(R.id.tvRegisterLink).setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }
    
    private void setupClickListeners() {
        btnLogin.setOnClickListener(v -> handleLogin());
        btnGoogleSignIn.setOnClickListener(v -> handleGoogleSignIn());
    }
    
    private void handleLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        
        if (!validateInput(email, password)) {
            return;
        }
        
        showLoading(true);
        
        authRepository.loginWithEmail(email, password)
                .addOnCompleteListener(task -> {
                    showLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show();
                        navigateToMain();
                    } else {
                        String errorMessage = getErrorMessage(task.getException());
                        showError(errorMessage);
                    }
                });
    }
    
    private void handleGoogleSignIn() {
        Intent signInIntent = googleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                if (account != null && account.getIdToken() != null) {
                    firebaseAuthWithGoogle(account.getIdToken());
                }
            } catch (ApiException e) {
                showError("Google sign in failed: " + e.getMessage());
            }
        }
    }
    
    private void firebaseAuthWithGoogle(String idToken) {
        showLoading(true);
        authRepository.signInWithGoogle(idToken)
                .addOnCompleteListener(task -> {
                    showLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Google sign in successful!", Toast.LENGTH_SHORT).show();
                        navigateToMain();
                    } else {
                        showError("Google authentication failed");
                    }
                });
    }
    
    private boolean validateInput(String email, String password) {
        boolean isValid = true;
        
        // Validate email
        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.error_email_required));
            isValid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.error_email_invalid));
            isValid = false;
        } else {
            tilEmail.setError(null);
        }
        
        // Validate password
        if (TextUtils.isEmpty(password)) {
            tilPassword.setError(getString(R.string.error_password_required));
            isValid = false;
        } else if (password.length() < 6) {
            tilPassword.setError(getString(R.string.error_password_short));
            isValid = false;
        } else {
            tilPassword.setError(null);
        }
        
        return isValid;
    }
    
    private String getErrorMessage(Exception exception) {
        if (exception == null) {
            return getString(R.string.error_unknown);
        }
        
        String message = exception.getMessage();
        if (message == null) {
            return getString(R.string.error_unknown);
        }
        
        // Handle specific Firebase Auth errors
        if (message.contains("network")) {
            return getString(R.string.error_network);
        } else if (message.contains("invalid-email")) {
            return getString(R.string.error_email_invalid);
        } else if (message.contains("user-not-found") || message.contains("wrong-password")) {
            return getString(R.string.error_login_failed);
        }
        
        return getString(R.string.error_login_failed);
    }
    
    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
    
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!show);
        btnGoogleSignIn.setEnabled(!show);
    }
    
    private void navigateToMain() {
        Intent intent = new Intent(LoginActivity.this, com.example.friendzy.MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}

