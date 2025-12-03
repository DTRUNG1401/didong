package com.example.friendzy.ui.create;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import com.example.friendzy.R;
import com.example.friendzy.auth.AuthRepository;
import com.example.friendzy.models.Post;
import com.example.friendzy.models.User;
import com.example.friendzy.repositories.PostRepository;
import com.example.friendzy.repositories.UserRepository;
import com.example.friendzy.utils.ImageUtils;
import com.example.friendzy.utils.VideoUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.storage.OnProgressListener;
import com.google.firebase.storage.UploadTask;
import com.squareup.picasso.Picasso;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fragment để tạo bài viết mới
 * Hỗ trợ: chọn ảnh/video, compress, upload, hashtag, mention, draft
 */
public class CreatePostFragment extends Fragment {
    
    private static final String TAG = "CreatePostFragment";
    private static final int REQUEST_CODE_GALLERY_IMAGE = 1001;
    private static final int REQUEST_CODE_GALLERY_VIDEO = 1002;
    private static final int REQUEST_CODE_CAMERA_IMAGE = 1003;
    private static final int REQUEST_CODE_CAMERA_VIDEO = 1004;
    private static final int PERMISSION_REQUEST_CAMERA = 2001;
    private static final int PERMISSION_REQUEST_STORAGE = 2002;
    
    private static final String PREFS_NAME = "create_post_drafts";
    private static final String KEY_DRAFT_CAPTION = "draft_caption";
    private static final String KEY_DRAFT_MEDIA_URI = "draft_media_uri";
    private static final String KEY_DRAFT_IS_VIDEO = "draft_is_video";
    
    // Views
    private MaterialCardView mediaCardView;
    private MaterialCardView addMediaCardView;
    private androidx.recyclerview.widget.RecyclerView mediaRecyclerView;
    private MaterialButton selectPhotosButton;
    private MaterialButton selectVideosButton;
    private com.google.android.material.floatingactionbutton.FloatingActionButton closeButton;
    private MaterialCardView captionCardView;
    private TextInputEditText captionEditText;
    private MaterialButton postButton;
    private FrameLayout progressOverlay;
    private ProgressBar progressBar;
    private TextView progressText;
    private TextView progressPercent;
    
    // Data
    private Uri selectedMediaUri;
    private boolean isVideo = false;
    private File compressedImageFile;
    private File compressedVideoFile;
    private String currentMediaPath;
    private com.example.friendzy.adapters.MediaPreviewAdapter mediaAdapter;
    
    // Repositories
    private AuthRepository authRepository;
    private UserRepository userRepository;
    private PostRepository postRepository;
    
    // User info
    private User currentUser;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_create_post, container, false);
        
        initViews(view);
        initRepositories();
        setupToolbar(view);
        setupClickListeners();
        loadDraft();
        
        return view;
    }
    
    private void initViews(View view) {
        mediaCardView = view.findViewById(R.id.mediaCardView);
        addMediaCardView = view.findViewById(R.id.addMediaCardView);
        mediaRecyclerView = view.findViewById(R.id.mediaRecyclerView);
        selectPhotosButton = view.findViewById(R.id.selectPhotosButton);
        selectVideosButton = view.findViewById(R.id.selectVideosButton);
        closeButton = view.findViewById(R.id.closeButton);
        captionCardView = view.findViewById(R.id.captionCardView);
        captionEditText = view.findViewById(R.id.captionEditText);
        postButton = view.findViewById(R.id.postButton);
        progressOverlay = view.findViewById(R.id.progressOverlay);
        progressBar = view.findViewById(R.id.progressBar);
        progressText = view.findViewById(R.id.progressText);
        progressPercent = view.findViewById(R.id.progressPercent);
        
        // Setup RecyclerView
        setupMediaRecyclerView();
    }
    
    private void setupMediaRecyclerView() {
        mediaAdapter = new com.example.friendzy.adapters.MediaPreviewAdapter(position -> {
            // Remove media item
            mediaAdapter.removeMediaItem(position);
            if (mediaAdapter.getMediaItems().isEmpty()) {
                mediaCardView.setVisibility(View.GONE);
                addMediaCardView.setVisibility(View.VISIBLE);
                selectedMediaUri = null;
            }
            updatePostButtonState();
        });
        
        mediaRecyclerView.setAdapter(mediaAdapter);
        mediaRecyclerView.setLayoutManager(
            new androidx.recyclerview.widget.GridLayoutManager(requireContext(), 3)
        );
    }
    
    private void initRepositories() {
        authRepository = new AuthRepository();
        userRepository = new UserRepository();
        postRepository = new PostRepository();
        
        // Load current user info
        loadCurrentUser();
    }
    
    private void loadCurrentUser() {
        if (authRepository.getCurrentUser() == null) {
            return;
        }
        
        String userId = authRepository.getCurrentUser().getUid();
        userRepository.getUser(userId)
                .addOnSuccessListener(user -> {
                    currentUser = user;
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading user", e);
                });
    }
    
    private void setupToolbar(View view) {
        // Close button instead of toolbar
        if (closeButton != null) {
            closeButton.setOnClickListener(v -> {
                saveDraft();
                if (getActivity() != null) {
                    getActivity().onBackPressed();
                }
            });
        }
    }
    
    private void setupClickListeners() {
        // Select photos button
        if (selectPhotosButton != null) {
            selectPhotosButton.setOnClickListener(v -> requestStoragePermissionAndPickImage());
        }
        
        // Select videos button
        if (selectVideosButton != null) {
            selectVideosButton.setOnClickListener(v -> requestStoragePermissionAndPickVideo());
        }
        
        // Add media card (fallback)
        addMediaCardView.setOnClickListener(v -> showMediaSelectionDialog());
        
        // Post button
        postButton.setOnClickListener(v -> createPost());
        
        // Caption text watcher - enable post button when text or media is available
        captionEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePostButtonState();
            }
            
            @Override
            public void afterTextChanged(Editable s) {}
        });
    }
    
    private void showMediaSelectionDialog() {
        String[] options = {
                getString(R.string.select_image),
                getString(R.string.select_video),
                getString(R.string.take_photo),
                getString(R.string.record_video)
        };
        
        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.add_photo_or_video))
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: // Select Image
                            requestStoragePermissionAndPickImage();
                            break;
                        case 1: // Select Video
                            requestStoragePermissionAndPickVideo();
                            break;
                        case 2: // Take Photo
                            requestCameraPermissionAndTakePhoto();
                            break;
                        case 3: // Record Video
                            requestCameraPermissionAndRecordVideo();
                            break;
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
    
    private void requestStoragePermissionAndPickImage() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ uses granular permissions
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_MEDIA_IMAGES) 
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(requireActivity(),
                        new String[]{Manifest.permission.READ_MEDIA_IMAGES},
                        PERMISSION_REQUEST_STORAGE);
            } else {
                pickImageFromGallery();
            }
        } else {
            // Android 12 and below
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_EXTERNAL_STORAGE) 
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(requireActivity(),
                        new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                        PERMISSION_REQUEST_STORAGE);
            } else {
                pickImageFromGallery();
            }
        }
    }
    
    private void requestStoragePermissionAndPickVideo() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_MEDIA_VIDEO) 
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(requireActivity(),
                        new String[]{Manifest.permission.READ_MEDIA_VIDEO},
                        PERMISSION_REQUEST_STORAGE);
            } else {
                pickVideoFromGallery();
            }
        } else {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_EXTERNAL_STORAGE) 
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(requireActivity(),
                        new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                        PERMISSION_REQUEST_STORAGE);
            } else {
                pickVideoFromGallery();
            }
        }
    }
    
    private void requestCameraPermissionAndTakePhoto() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) 
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(requireActivity(),
                    new String[]{Manifest.permission.CAMERA},
                    PERMISSION_REQUEST_CAMERA);
        } else {
            takePhoto();
        }
    }
    
    private void requestCameraPermissionAndRecordVideo() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) 
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(requireActivity(),
                    new String[]{Manifest.permission.CAMERA},
                    PERMISSION_REQUEST_CAMERA);
        } else {
            recordVideo();
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            switch (requestCode) {
                case PERMISSION_REQUEST_CAMERA:
                    // User will need to click again to take photo/record video
                    break;
                case PERMISSION_REQUEST_STORAGE:
                    // User will need to click again to pick from gallery
                    break;
            }
        } else {
            Toast.makeText(requireContext(), getString(R.string.permission_denied), Toast.LENGTH_SHORT).show();
        }
    }
    
    private void pickImageFromGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        // Enable multi-select
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, REQUEST_CODE_GALLERY_IMAGE);
    }
    
    private void pickVideoFromGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI);
        // Enable multi-select
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, REQUEST_CODE_GALLERY_VIDEO);
    }
    
    private void takePhoto() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(requireContext().getPackageManager()) != null) {
            File photoFile = createImageFile();
            if (photoFile != null) {
                Uri photoUri = FileProvider.getUriForFile(requireContext(),
                        requireContext().getPackageName() + ".fileprovider",
                        photoFile);
                intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
                startActivityForResult(intent, REQUEST_CODE_CAMERA_IMAGE);
            }
        }
    }
    
    private void recordVideo() {
        Intent intent = new Intent(MediaStore.ACTION_VIDEO_CAPTURE);
        if (intent.resolveActivity(requireContext().getPackageManager()) != null) {
            File videoFile = createVideoFile();
            if (videoFile != null) {
                Uri videoUri = FileProvider.getUriForFile(requireContext(),
                        requireContext().getPackageName() + ".fileprovider",
                        videoFile);
                intent.putExtra(MediaStore.EXTRA_OUTPUT, videoUri);
                intent.putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 1); // High quality
                startActivityForResult(intent, REQUEST_CODE_CAMERA_VIDEO);
            }
        }
    }
    
    private File createImageFile() {
        try {
            String imageFileName = "JPEG_" + System.currentTimeMillis() + "_";
            File storageDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            File image = File.createTempFile(imageFileName, ".jpg", storageDir);
            currentMediaPath = image.getAbsolutePath();
            return image;
        } catch (IOException e) {
            Log.e(TAG, "Error creating image file", e);
            return null;
        }
    }
    
    private File createVideoFile() {
        try {
            String videoFileName = "VIDEO_" + System.currentTimeMillis() + "_";
            File storageDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_MOVIES);
            File video = File.createTempFile(videoFileName, ".mp4", storageDir);
            currentMediaPath = video.getAbsolutePath();
            return video;
        } catch (IOException e) {
            Log.e(TAG, "Error creating video file", e);
            return null;
        }
    }
    
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (resultCode != android.app.Activity.RESULT_OK) {
            return;
        }
        
        switch (requestCode) {
            case REQUEST_CODE_GALLERY_IMAGE:
                if (data != null) {
                    // Handle multiple images
                    if (data.getClipData() != null) {
                        // Multiple items selected
                        int count = data.getClipData().getItemCount();
                        for (int i = 0; i < count; i++) {
                            Uri imageUri = data.getClipData().getItemAt(i).getUri();
                            processAndAddMedia(imageUri, false);
                        }
                    } else if (data.getData() != null) {
                        // Single item selected
                        processAndAddMedia(data.getData(), false);
                    }
                }
                break;
                
            case REQUEST_CODE_GALLERY_VIDEO:
                if (data != null) {
                    // Handle multiple videos
                    if (data.getClipData() != null) {
                        // Multiple items selected
                        int count = data.getClipData().getItemCount();
                        for (int i = 0; i < count; i++) {
                            Uri videoUri = data.getClipData().getItemAt(i).getUri();
                            processAndAddMedia(videoUri, true);
                        }
                    } else if (data.getData() != null) {
                        // Single item selected
                        processAndAddMedia(data.getData(), true);
                    }
                }
                break;
                
            case REQUEST_CODE_CAMERA_IMAGE:
                if (currentMediaPath != null) {
                    processAndAddMedia(Uri.fromFile(new File(currentMediaPath)), false);
                }
                break;
                
            case REQUEST_CODE_CAMERA_VIDEO:
                if (currentMediaPath != null) {
                    processAndAddMedia(Uri.fromFile(new File(currentMediaPath)), true);
                }
                break;
        }
    }
    
    private void processAndAddMedia(Uri uri, boolean isVideoFile) {
        selectedMediaUri = uri;
        isVideo = isVideoFile;
        processSelectedMedia();
    }
    
    private void processSelectedMedia() {
        if (selectedMediaUri == null) {
            return;
        }
        
        if (isVideo) {
            // For video, nén trước khi preview để giảm dung lượng upload
            compressAndShowVideo();
        } else {
            // For image, compress first
            compressAndShowImage();
        }
        
        updatePostButtonState();
    }
    
    private void compressAndShowImage() {
        String imagePath = getRealPathFromURI(selectedMediaUri);
        if (imagePath == null) {
            Toast.makeText(requireContext(), getString(R.string.error_loading_image), Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show loading
        progressOverlay.setVisibility(View.VISIBLE);
        progressText.setText(getString(R.string.compressing_media));
        progressPercent.setVisibility(View.GONE);
        
        // Compress in background
        new Thread(() -> {
            compressedImageFile = ImageUtils.resizeAndCompressImage(imagePath);
            
            requireActivity().runOnUiThread(() -> {
                progressOverlay.setVisibility(View.GONE);
                
                if (compressedImageFile != null) {
                    selectedMediaUri = Uri.fromFile(compressedImageFile);
                    showImagePreview();
                } else {
                    Toast.makeText(requireContext(), getString(R.string.error_compressing_image), Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }
    
    private void showImagePreview() {
        mediaCardView.setVisibility(View.VISIBLE);
        // Keep add media card visible for adding more
        addMediaCardView.setVisibility(View.VISIBLE);
        
        // Add media to adapter
        com.example.friendzy.adapters.MediaPreviewAdapter.MediaItem item = 
            new com.example.friendzy.adapters.MediaPreviewAdapter.MediaItem(selectedMediaUri, false);
        mediaAdapter.addMediaItem(item);
    }
    
    private void compressAndShowVideo() {
        if (selectedMediaUri == null) {
            return;
        }
        
        // Check if video needs compression
        VideoUtils.VideoInfo videoInfo = VideoUtils.getVideoInfo(requireContext(), selectedMediaUri);
        if (videoInfo == null) {
            Toast.makeText(requireContext(), getString(R.string.error_loading_video), Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show loading
        progressOverlay.setVisibility(View.VISIBLE);
        progressText.setText(getString(R.string.compressing_media));
        progressPercent.setVisibility(View.VISIBLE);
        progressPercent.setText("0%");
        
        // Create output file for compressed video
        File outputDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_MOVIES);
        if (outputDir == null) {
            outputDir = requireContext().getFilesDir();
        }
        File compressedVideoDir = new File(outputDir, "compressed_videos");
        if (!compressedVideoDir.exists()) {
            compressedVideoDir.mkdirs();
        }
        
        String outputFileName = "compressed_" + System.currentTimeMillis() + ".mp4";
        compressedVideoFile = new File(compressedVideoDir, outputFileName);
        
        // Start compression
        VideoUtils.compressVideo(
                requireContext(),
                selectedMediaUri,
                compressedVideoFile,
                new VideoUtils.CompressionListener() {
                    @Override
                    public void onCompressionStarted() {
                        Log.d(TAG, "Video compression started");
                    }
                    
                    @Override
                    public void onCompressionProgress(float progress) {
                        requireActivity().runOnUiThread(() -> {
                            progressPercent.setText(String.format("%.0f%%", progress * 100));
                        });
                    }
                    
                    @Override
                    public void onCompressionCompleted(File outputFile) {
                        requireActivity().runOnUiThread(() -> {
                            progressOverlay.setVisibility(View.GONE);
                            
                            // Update selectedMediaUri to use compressed video
                            selectedMediaUri = Uri.fromFile(outputFile);
                            compressedVideoFile = outputFile;
                            
                            // Show preview
                            showVideoPreview();
                            
                            // Show success message
                            long originalSize = videoInfo.fileSizeBytes;
                            long compressedSize = outputFile.length();
                            double compressionRatio = (1.0 - (double) compressedSize / originalSize) * 100;
                            
                            String message = String.format(
                                    "Video compressed! Saved %.1f%% (%.1f MB -> %.1f MB)",
                                    compressionRatio,
                                    originalSize / (1024.0 * 1024.0),
                                    compressedSize / (1024.0 * 1024.0)
                            );
                            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                            
                            updatePostButtonState();
                        });
                    }
                    
                    @Override
                    public void onCompressionFailed(Throwable exception) {
                        requireActivity().runOnUiThread(() -> {
                            progressOverlay.setVisibility(View.GONE);
                            Log.e(TAG, "Video compression failed", exception);
                            Toast.makeText(requireContext(), 
                                    getString(R.string.error_compressing_video), 
                                    Toast.LENGTH_LONG).show();
                            
                            // Show original video preview anyway
                            showVideoPreview();
                        });
                    }
                });
    }
    
    private void showVideoPreview() {
        mediaCardView.setVisibility(View.VISIBLE);
        // Keep add media card visible for adding more
        addMediaCardView.setVisibility(View.VISIBLE);
        
        // Add video to adapter
        com.example.friendzy.adapters.MediaPreviewAdapter.MediaItem item = 
            new com.example.friendzy.adapters.MediaPreviewAdapter.MediaItem(selectedMediaUri, true);
        mediaAdapter.addMediaItem(item);
    }
    
    private void removeMedia() {
        selectedMediaUri = null;
        isVideo = false;
        compressedImageFile = null;
        compressedVideoFile = null;
        currentMediaPath = null;
        
        mediaCardView.setVisibility(View.GONE);
        addMediaCardView.setVisibility(View.VISIBLE);
        
        updatePostButtonState();
    }
    
    private String getRealPathFromURI(Uri contentUri) {
        try {
            android.database.Cursor cursor = requireContext().getContentResolver()
                    .query(contentUri, null, null, null, null);
            if (cursor == null) {
                return contentUri.getPath();
            }
            cursor.moveToFirst();
            int index = cursor.getColumnIndex(MediaStore.Images.ImageColumns.DATA);
            String path = cursor.getString(index);
            cursor.close();
            return path;
        } catch (Exception e) {
            Log.e(TAG, "Error getting real path", e);
            // Fallback to URI path
            return contentUri.getPath();
        }
    }
    
    private void updatePostButtonState() {
        String caption = captionEditText.getText().toString().trim();
        boolean hasText = !caption.isEmpty();
        boolean hasMedia = mediaAdapter != null && !mediaAdapter.getMediaItems().isEmpty();
        // Enable button if user has text OR media (or both)
        postButton.setEnabled(hasText || hasMedia);
    }
    
    private void createPost() {
        if (authRepository.getCurrentUser() == null || currentUser == null) {
            Toast.makeText(requireContext(), getString(R.string.user_not_logged_in), Toast.LENGTH_SHORT).show();
            return;
        }
        
        String caption = captionEditText.getText().toString().trim();
        
        // Check if user has at least text or media
        if (caption.isEmpty() && selectedMediaUri == null) {
            Toast.makeText(requireContext(), getString(R.string.error_no_content), Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Extract hashtags and mentions
        List<String> hashtags = extractHashtags(caption);
        List<String> mentions = extractMentions(caption);
        
        // Show progress
        showProgress(true);
        progressText.setText(getString(R.string.uploading));
        
        // Create post document first to get postId
        Post post = new Post();
        post.setUserId(authRepository.getCurrentUser().getUid());
        post.setUsername(currentUser.getUsername());
        
        // Set avatar URL, handle empty string case
        String avatarUrl = currentUser.getAvatarUrl();
        if (avatarUrl != null && !avatarUrl.trim().isEmpty()) {
            post.setUserAvatarUrl(avatarUrl);
        } else {
            post.setUserAvatarUrl(null); // Set to null if empty
        }
        
        post.setCaption(caption);
        post.setHashtags(hashtags);
        post.setMentions(mentions);
        
        postRepository.createPost(post)
                .addOnSuccessListener(postId -> {
                    // Upload all media if available
                    List<com.example.friendzy.adapters.MediaPreviewAdapter.MediaItem> mediaItems = 
                        mediaAdapter.getMediaItems();
                    
                    if (!mediaItems.isEmpty()) {
                        uploadAllMedia(postId, mediaItems);
                    } else {
                        // No media, just finish
                        clearDraft();
                        showProgress(false);
                        Toast.makeText(requireContext(), getString(R.string.post_uploaded), Toast.LENGTH_SHORT).show();
                        
                        // Reset form
                        resetForm();
                        
                        // Navigate to home
                        if (getActivity() != null && getActivity() instanceof com.example.friendzy.MainActivity) {
                            ((com.example.friendzy.MainActivity) getActivity()).navigateToHome();
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating post", e);
                    showProgress(false);
                    Toast.makeText(requireContext(), getString(R.string.error_upload_failed), Toast.LENGTH_LONG).show();
                });
    }
    
    private void uploadAllMedia(String postId, List<com.example.friendzy.adapters.MediaPreviewAdapter.MediaItem> mediaItems) {
        List<String> imageUrls = new ArrayList<>();
        List<String> videoUrls = new ArrayList<>();
        final int[] uploadedCount = {0};
        final int totalCount = mediaItems.size();
        
        for (int i = 0; i < mediaItems.size(); i++) {
            com.example.friendzy.adapters.MediaPreviewAdapter.MediaItem item = mediaItems.get(i);
            final int index = i;
            
            OnProgressListener<UploadTask.TaskSnapshot> progressListener = snapshot -> {
                double progress = (100.0 * snapshot.getBytesTransferred()) / snapshot.getTotalByteCount();
                int overallProgress = (int) ((uploadedCount[0] * 100 + progress) / totalCount);
                progressPercent.setText(String.format("%d%%", overallProgress));
            };
            
            if (item.isVideo) {
                // Upload video
                postRepository.uploadPostVideo(postId, item.uri, progressListener)
                        .addOnSuccessListener(videoUrl -> {
                            videoUrls.add(videoUrl);
                            uploadedCount[0]++;
                            
                            if (uploadedCount[0] == totalCount) {
                                updatePostWithAllMedia(postId, imageUrls, videoUrls);
                            }
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error uploading video " + index, e);
                            uploadedCount[0]++;
                            
                            if (uploadedCount[0] == totalCount) {
                                updatePostWithAllMedia(postId, imageUrls, videoUrls);
                            }
                        });
            } else {
                // Upload image
                postRepository.uploadPostImage(postId, item.uri, index, progressListener)
                        .addOnSuccessListener(imageUrl -> {
                            imageUrls.add(imageUrl);
                            uploadedCount[0]++;
                            
                            if (uploadedCount[0] == totalCount) {
                                updatePostWithAllMedia(postId, imageUrls, videoUrls);
                            }
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error uploading image " + index, e);
                            uploadedCount[0]++;
                            
                            if (uploadedCount[0] == totalCount) {
                                updatePostWithAllMedia(postId, imageUrls, videoUrls);
                            }
                        });
            }
        }
    }
    
    private void updatePostWithAllMedia(String postId, List<String> imageUrls, List<String> videoUrls) {
        java.util.Map<String, Object> updates = new java.util.HashMap<>();
        
        if (!imageUrls.isEmpty()) {
            updates.put("imageUrls", imageUrls);
        }
        if (!videoUrls.isEmpty()) {
            updates.put("videoUrls", videoUrls);
            // For backward compatibility, also set videoUrl to first video
            updates.put("videoUrl", videoUrls.get(0));
        }
        
        postRepository.getFirestore().collection("posts").document(postId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    clearDraft();
                    showProgress(false);
                    Toast.makeText(requireContext(), getString(R.string.post_uploaded), Toast.LENGTH_SHORT).show();
                    
                    // Reset form
                    resetForm();
                    
                    // Navigate to home
                    if (getActivity() != null && getActivity() instanceof com.example.friendzy.MainActivity) {
                        ((com.example.friendzy.MainActivity) getActivity()).navigateToHome();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating post with media URLs", e);
                    showProgress(false);
                    Toast.makeText(requireContext(), getString(R.string.error_upload_failed), Toast.LENGTH_LONG).show();
                });
    }
    
    private void uploadVideo(String postId) {
        // Use compressed video if available, otherwise use original
        Uri videoUri = (compressedVideoFile != null && compressedVideoFile.exists()) 
                ? Uri.fromFile(compressedVideoFile) 
                : selectedMediaUri;
        
        if (videoUri == null) {
            return;
        }
        
        // Generate local thumbnail file from video
        File thumbnailFile = com.example.friendzy.utils.VideoUtils.generateVideoThumbnailFile(requireContext(), videoUri);
        
        OnProgressListener<UploadTask.TaskSnapshot> progressListener = snapshot -> {
            double progress = (100.0 * snapshot.getBytesTransferred()) / snapshot.getTotalByteCount();
            progressPercent.setText(String.format("%.0f%%", progress));
        };
        
        postRepository.uploadPostVideo(postId, videoUri, progressListener)
                .addOnSuccessListener(videoUrl -> {
                    // After video uploaded, upload thumbnail if available
                    if (thumbnailFile != null && thumbnailFile.exists()) {
                        Uri thumbUri = Uri.fromFile(thumbnailFile);
                        postRepository.uploadPostVideoThumbnail(postId, thumbUri, null)
                                .addOnSuccessListener(thumbnailUrl -> {
                                    updatePostWithVideoAndThumbnail(postId, videoUrl, thumbnailUrl);
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error uploading video thumbnail", e);
                                    // Fallback: update only videoUrl
                                    updatePostWithVideoAndThumbnail(postId, videoUrl, null);
                                });
                    } else {
                        // No thumbnail, just update videoUrl
                        updatePostWithVideoAndThumbnail(postId, videoUrl, null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error uploading video", e);
                    showProgress(false);
                    Toast.makeText(requireContext(), getString(R.string.error_upload_failed), Toast.LENGTH_LONG).show();
                });
    }
    
    private void updatePostWithVideoAndThumbnail(String postId, String videoUrl, @Nullable String thumbnailUrl) {
        java.util.Map<String, Object> updates = new java.util.HashMap<>();
        updates.put("videoUrl", videoUrl);
        if (thumbnailUrl != null) {
            updates.put("videoThumbnailUrl", thumbnailUrl);
        }
        
        postRepository.getFirestore().collection("posts").document(postId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    clearDraft();
                    showProgress(false);
                    Toast.makeText(requireContext(), getString(R.string.post_uploaded), Toast.LENGTH_SHORT).show();
                    
                    // Reset form
                    resetForm();
                    
                    // Navigate to home
                    if (getActivity() != null && getActivity() instanceof com.example.friendzy.MainActivity) {
                        ((com.example.friendzy.MainActivity) getActivity()).navigateToHome();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating post with video URL/thumbnail", e);
                    showProgress(false);
                    Toast.makeText(requireContext(), getString(R.string.error_upload_failed), Toast.LENGTH_LONG).show();
                });
    }
    
    private List<String> extractHashtags(String text) {
        List<String> hashtags = new ArrayList<>();
        Pattern pattern = Pattern.compile("#(\\w+)");
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            hashtags.add(matcher.group(1).toLowerCase());
        }
        return hashtags;
    }
    
    private List<String> extractMentions(String text) {
        List<String> mentions = new ArrayList<>();
        Pattern pattern = Pattern.compile("@(\\w+)");
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            mentions.add(matcher.group(1).toLowerCase());
        }
        // TODO: Resolve usernames to userIds
        return mentions;
    }
    
    private void showProgress(boolean show) {
        progressOverlay.setVisibility(show ? View.VISIBLE : View.GONE);
        progressPercent.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            progressPercent.setText("0%");
        }
    }
    
    private void resetForm() {
        captionEditText.setText("");
        
        // Clean up compressed files
        if (compressedImageFile != null && compressedImageFile.exists()) {
            compressedImageFile.delete();
        }
        if (compressedVideoFile != null && compressedVideoFile.exists()) {
            compressedVideoFile.delete();
        }
        
        removeMedia();
    }
    
    // Draft functionality
    private void saveDraft() {
        if (selectedMediaUri == null && captionEditText.getText().toString().trim().isEmpty()) {
            return; // Nothing to save
        }
        
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        
        editor.putString(KEY_DRAFT_CAPTION, captionEditText.getText().toString());
        if (selectedMediaUri != null) {
            editor.putString(KEY_DRAFT_MEDIA_URI, selectedMediaUri.toString());
            editor.putBoolean(KEY_DRAFT_IS_VIDEO, isVideo);
        } else {
            editor.remove(KEY_DRAFT_MEDIA_URI);
            editor.remove(KEY_DRAFT_IS_VIDEO);
        }
        
        editor.apply();
    }
    
    private void loadDraft() {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String caption = prefs.getString(KEY_DRAFT_CAPTION, "");
        String mediaUriString = prefs.getString(KEY_DRAFT_MEDIA_URI, null);
        boolean draftIsVideo = prefs.getBoolean(KEY_DRAFT_IS_VIDEO, false);
        
        if (!caption.isEmpty()) {
            captionEditText.setText(caption);
        }
        
        if (mediaUriString != null) {
            selectedMediaUri = Uri.parse(mediaUriString);
            isVideo = draftIsVideo;
            if (isVideo) {
                showVideoPreview();
            } else {
                showImagePreview();
            }
        }
    }
    
    private void clearDraft() {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
    }
    
    @Override
    public void onPause() {
        super.onPause();
        saveDraft();
    }
}
