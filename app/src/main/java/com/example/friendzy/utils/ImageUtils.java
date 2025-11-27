package com.example.friendzy.utils;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Utilities cho xử lý ảnh
 * Bao gồm: resize, compress, upload
 */
public class ImageUtils {
    private static final String TAG = "ImageUtils";
    private static final int MAX_IMAGE_WIDTH = 1080;
    private static final int MAX_IMAGE_HEIGHT = 1080;
    private static final int COMPRESSION_QUALITY = 85;
    
    /**
     * Resize và compress ảnh trước khi upload (sử dụng kích thước mặc định)
     * @param imagePath Đường dẫn file ảnh gốc
     * @return File đã được resize và compress, hoặc null nếu có lỗi
     */
    public static File resizeAndCompressImage(String imagePath) {
        return resizeAndCompressImage(imagePath, MAX_IMAGE_WIDTH, MAX_IMAGE_HEIGHT);
    }
    
    /**
     * Tính toán inSampleSize để resize ảnh
     */
    private static int calculateInSampleSize(BitmapFactory.Options options, 
                                            int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;
        
        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;
            
            while ((halfHeight / inSampleSize) >= reqHeight 
                    && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        
        return inSampleSize;
    }
    
    /**
     * Xử lý rotation của ảnh dựa trên EXIF data
     */
    private static Bitmap handleImageRotation(Bitmap bitmap, String imagePath) {
        try {
            ExifInterface exif = new ExifInterface(imagePath);
            int orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            );
            
            Matrix matrix = new Matrix();
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.postRotate(90);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.postRotate(180);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.postRotate(270);
                    break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    matrix.postScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    matrix.postScale(1, -1);
                    break;
                default:
                    return bitmap;
            }
            
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), 
                                     bitmap.getHeight(), matrix, true);
        } catch (IOException e) {
            Log.e(TAG, "Error reading EXIF data", e);
            return bitmap;
        }
    }
    
    /**
     * Compress ảnh avatar (kích thước nhỏ hơn: 400x400)
     */
    public static File compressAvatar(String imagePath) {
        return resizeAndCompressImage(imagePath, 400, 400);
    }
    
    /**
     * Resize và compress ảnh với kích thước tùy chỉnh
     */
    public static File resizeAndCompressImage(String imagePath, int maxWidth, int maxHeight) {
        try {
            File originalFile = new File(imagePath);
            if (!originalFile.exists()) {
                Log.e(TAG, "Image file does not exist: " + imagePath);
                return null;
            }
            
            // Đọc ảnh gốc
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(imagePath, options);
            
            // Tính toán scale factor
            int scaleFactor = calculateInSampleSize(options, maxWidth, maxHeight);
            
            // Decode ảnh với scale factor
            options.inJustDecodeBounds = false;
            options.inSampleSize = scaleFactor;
            Bitmap bitmap = BitmapFactory.decodeFile(imagePath, options);
            
            if (bitmap == null) {
                Log.e(TAG, "Failed to decode image");
                return null;
            }
            
            // Xử lý rotation nếu cần
            bitmap = handleImageRotation(bitmap, imagePath);
            
            // Resize nếu vẫn còn lớn
            if (bitmap.getWidth() > maxWidth || bitmap.getHeight() > maxHeight) {
                bitmap = Bitmap.createScaledBitmap(
                    bitmap,
                    maxWidth,
                    maxHeight,
                    true
                );
            }
            
            // Compress và lưu vào file mới
            File compressedFile = new File(originalFile.getParent(), "compressed_" + originalFile.getName());
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, COMPRESSION_QUALITY, outputStream);
            
            FileOutputStream fileOutputStream = new FileOutputStream(compressedFile);
            fileOutputStream.write(outputStream.toByteArray());
            fileOutputStream.flush();
            fileOutputStream.close();
            
            // Recycle bitmap để giải phóng memory
            bitmap.recycle();
            
            Log.d(TAG, "Image compressed successfully. Original: " + originalFile.length() + 
                  " bytes, Compressed: " + compressedFile.length() + " bytes");
            
            return compressedFile;
            
        } catch (Exception e) {
            Log.e(TAG, "Error compressing image", e);
            return null;
        }
    }
}
