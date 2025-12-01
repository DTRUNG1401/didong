package com.example.friendzy.ui.post;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.example.friendzy.R;
import com.example.friendzy.models.Post;
import com.example.friendzy.repositories.PostRepository;
import com.example.friendzy.utils.ImageUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.squareup.picasso.Picasso;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class EditPostActivity extends AppCompatActivity {
    private static final String TAG = "EditPostActivity";
    private static final String EXTRA_POST_ID = "post_id";
    
    private MaterialToolbar toolbar;
    private ImageView ivPostImage;
    private ImageButton btnRemoveImage, btnChangeImage;
    private TextInputEditText etCaption;
    private MaterialButton btnSave;
    private ProgressBar progressBar;
    private View imageContainer;
    
    private PostRepository postRepository;
    private String postId;
    private Post currentPost;
    private Uri newImageUri;
    private boolean removeImage = false;
    
    private ActivityResultLauncher<String> imagePickerLauncher;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_post);
        
        postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId == null || postId.isEmpty()) {
            Toast.makeText(this, "Post not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        postRepository = new PostRepository();
        
        initViews();
        setupToolbar();
        setupImagePicker();
        setupListeners();
        loadPost();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        ivPostImage = findViewById(R.id.ivPostImage);
        btnRemoveImage = findViewById(R.id.btnRemoveImage);
        btnChangeImage = findViewById(R.id.btnChangeImage);
        etCaption = findViewById(R.id.etCaption);
        btnSave = findViewById(R.id.btnSave);
        progressBar = findViewById(R.id.progressBar);
        imageContainer = findViewById(R.id.imageContainer);
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle("Edit Post");
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }
    
    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    newImageUri = uri;
                    removeImage = false;
                    displayImage(uri.toString(), true);
                }
            }
        );
    }
    
    private void setupListeners() {
        btnRemoveImage.setOnClickListener(v -> {
            removeImage = true;
            newImageUri = null;
            imageContainer.setVisibility(View.GONE);
        });
        
        btnChangeImage.setOnClickListener(v -> {
            imagePickerLauncher.launch("image/*");
        });
        
        btnSave.setOnClickListener(v -> saveChanges());
    }
    
    private void loadPost() {
        progressBar.setVisibility(View.VISIBLE);
        
        postRepository.getPost(postId)
            .addOnSuccessListener(post -> {
                progressBar.setVisibility(View.GONE);
                if (post != null) {
                    currentPost = post;
                    displayPost(post);
                } else {
                    Toast.makeText(this, "Post not found", Toast.LENGTH_SHORT).show();
                    finish();
                }
            })
            .addOnFailureListener(e -> {
                progressBar.setVisibility(View.GONE);
                Log.e(TAG, "Error loading post", e);
                Toast.makeText(this, "Failed to load post", Toast.LENGTH_SHORT).show();
                finish();
            });
    }
    
    private void displayPost(Post post) {
        // Set caption
        if (post.getCaption() != null) {
            etCaption.setText(post.getCaption());
        }
        
        // Display image if exists
        if (post.hasImages() && !post.getImageUrls().isEmpty()) {
            displayImage(post.getImageUrls().get(0), false);
        } else {
            imageContainer.setVisibility(View.GONE);
        }
    }
    
    private void displayImage(String imageUrl, boolean isNewImage) {
        imageContainer.setVisibility(View.VISIBLE);
        
        if (isNewImage) {
            // Load from URI
            Picasso.get()
                .load(imageUrl)
                .placeholder(R.drawable.ic_launcher_foreground)
                .into(ivPostImage);
        } else {
            // Load from URL
            Picasso.get()
                .load(imageUrl)
                .placeholder(R.drawable.ic_launcher_foreground)
                .error(R.drawable.ic_launcher_foreground)
                .into(ivPostImage);
        }
    }
    
    private void saveChanges() {
        String newCaption = etCaption.getText() != null ? etCaption.getText().toString().trim() : "";
        
        // Check if anything changed
        boolean captionChanged = !newCaption.equals(currentPost.getCaption() != null ? currentPost.getCaption() : "");
        boolean imageChanged = newImageUri != null || removeImage;
        
        if (!captionChanged && !imageChanged) {
            Toast.makeText(this, "No changes to save", Toast.LENGTH_SHORT).show();
            return;
        }
        
        btnSave.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        
        if (imageChanged) {
            // Handle image changes
            updatePostWithImage(newCaption);
        } else {
            // Only caption changed
            updateCaption(newCaption);
        }
    }
    
    private void updateCaption(String newCaption) {
        postRepository.updatePostCaption(postId, newCaption)
            .addOnSuccessListener(aVoid -> {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Post updated successfully", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            })
            .addOnFailureListener(e -> {
                progressBar.setVisibility(View.GONE);
                btnSave.setEnabled(true);
                Log.e(TAG, "Error updating caption", e);
                Toast.makeText(this, "Failed to update post", Toast.LENGTH_SHORT).show();
            });
    }
    
    private void updatePostWithImage(String newCaption) {
        if (removeImage) {
            // Remove old image and update post
            deleteOldImages()
                .addOnSuccessListener(aVoid -> {
                    updatePostData(newCaption, new ArrayList<>());
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to delete old images, continuing anyway", e);
                    updatePostData(newCaption, new ArrayList<>());
                });
        } else if (newImageUri != null) {
            // Upload new image
            uploadNewImage(newCaption);
        }
    }
    
    private void uploadNewImage(String newCaption) {
        // Get real path from URI
        String imagePath = getRealPathFromURI(newImageUri);
        if (imagePath == null) {
            progressBar.setVisibility(View.GONE);
            btnSave.setEnabled(true);
            Toast.makeText(this, "Failed to get image path", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Compress image first
        File compressedFile = ImageUtils.resizeAndCompressImage(imagePath);
        if (compressedFile == null) {
            progressBar.setVisibility(View.GONE);
            btnSave.setEnabled(true);
            Toast.makeText(this, "Failed to process image", Toast.LENGTH_SHORT).show();
            return;
        }
        
        Uri compressedUri = Uri.fromFile(compressedFile);
        
        // Delete old images first
        deleteOldImages()
            .addOnSuccessListener(aVoid -> {
                // Upload new image
                postRepository.uploadPostImage(postId, compressedUri, 0, null)
                    .addOnSuccessListener(downloadUrl -> {
                        List<String> newImageUrls = new ArrayList<>();
                        newImageUrls.add(downloadUrl);
                        updatePostData(newCaption, newImageUrls);
                    })
                    .addOnFailureListener(e -> {
                        progressBar.setVisibility(View.GONE);
                        btnSave.setEnabled(true);
                        Log.e(TAG, "Error uploading image", e);
                        Toast.makeText(this, "Failed to upload image", Toast.LENGTH_SHORT).show();
                    });
            })
            .addOnFailureListener(e -> {
                Log.w(TAG, "Failed to delete old images, continuing with upload", e);
                // Continue with upload even if delete failed
                postRepository.uploadPostImage(postId, compressedUri, 0, null)
                    .addOnSuccessListener(downloadUrl -> {
                        List<String> newImageUrls = new ArrayList<>();
                        newImageUrls.add(downloadUrl);
                        updatePostData(newCaption, newImageUrls);
                    })
                    .addOnFailureListener(uploadError -> {
                        progressBar.setVisibility(View.GONE);
                        btnSave.setEnabled(true);
                        Log.e(TAG, "Error uploading image", uploadError);
                        Toast.makeText(this, "Failed to upload image", Toast.LENGTH_SHORT).show();
                    });
            });
    }
    
    private com.google.android.gms.tasks.Task<Void> deleteOldImages() {
        if (currentPost == null || !currentPost.hasImages()) {
            return com.google.android.gms.tasks.Tasks.forResult(null);
        }
        
        List<com.google.android.gms.tasks.Task<Void>> deleteTasks = new ArrayList<>();
        
        for (int i = 0; i < currentPost.getImageUrls().size(); i++) {
            StorageReference imageRef = FirebaseStorage.getInstance().getReference()
                .child("posts")
                .child(postId)
                .child("images")
                .child("image_" + i + ".jpg");
            
            deleteTasks.add(imageRef.delete().continueWith(task -> null));
        }
        
        return com.google.android.gms.tasks.Tasks.whenAll(deleteTasks);
    }
    
    private void updatePostData(String newCaption, List<String> newImageUrls) {
        java.util.Map<String, Object> updates = new java.util.HashMap<>();
        updates.put("caption", newCaption);
        updates.put("imageUrls", newImageUrls);
        updates.put("updatedAt", com.google.firebase.Timestamp.now());
        updates.put("isEdited", true);
        
        postRepository.getFirestore()
            .collection("posts")
            .document(postId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Post updated successfully", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            })
            .addOnFailureListener(e -> {
                progressBar.setVisibility(View.GONE);
                btnSave.setEnabled(true);
                Log.e(TAG, "Error updating post data", e);
                Toast.makeText(this, "Failed to update post", Toast.LENGTH_SHORT).show();
            });
    }
    
    private String getRealPathFromURI(Uri contentUri) {
        String[] projection = {android.provider.MediaStore.Images.Media.DATA};
        android.database.Cursor cursor = null;
        try {
            cursor = getContentResolver().query(contentUri, projection, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int columnIndex = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Images.Media.DATA);
                return cursor.getString(columnIndex);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting real path from URI", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        
        // Fallback: try to copy to cache
        try {
            java.io.InputStream inputStream = getContentResolver().openInputStream(contentUri);
            if (inputStream != null) {
                File tempFile = new File(getCacheDir(), "temp_image_" + System.currentTimeMillis() + ".jpg");
                java.io.FileOutputStream outputStream = new java.io.FileOutputStream(tempFile);
                
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }
                
                outputStream.close();
                inputStream.close();
                
                return tempFile.getAbsolutePath();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error copying file to cache", e);
        }
        
        return null;
    }
    
    public static Intent createIntent(Context context, String postId) {
        Intent intent = new Intent(context, EditPostActivity.class);
        intent.putExtra(EXTRA_POST_ID, postId);
        return intent;
    }
}
