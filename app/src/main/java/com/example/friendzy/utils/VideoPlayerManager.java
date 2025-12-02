package com.example.friendzy.utils;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.cache.CacheDataSource;
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor;
import androidx.media3.datasource.cache.SimpleCache;

import java.io.File;

/**
 * Quản lý ExoPlayer + SimpleCache dùng chung cho app để tối ưu streaming video.
 */
public class VideoPlayerManager {
    private static final String TAG = "VideoPlayerManager";
    private static final long DEFAULT_CACHE_SIZE_BYTES = 200L * 1024L * 1024L; // 200MB

    private static SimpleCache simpleCache;
    private static CacheDataSource.Factory cacheDataSourceFactory;

    private VideoPlayerManager() {
        // No-op
    }

    private static synchronized void initCache(@NonNull Context context) {
        if (simpleCache != null && cacheDataSourceFactory != null) {
            return;
        }

        try {
            Context appContext = context.getApplicationContext();
            File cacheDir = new File(appContext.getCacheDir(), "video_cache");
            if (!cacheDir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                cacheDir.mkdirs();
            }

            LeastRecentlyUsedCacheEvictor evictor =
                    new LeastRecentlyUsedCacheEvictor(DEFAULT_CACHE_SIZE_BYTES);

            simpleCache = new SimpleCache(cacheDir, evictor);

            DataSource.Factory upstreamFactory =
                    new DefaultHttpDataSource.Factory()
                            .setAllowCrossProtocolRedirects(true);

            cacheDataSourceFactory = new CacheDataSource.Factory()
                    .setCache(simpleCache)
                    .setUpstreamDataSourceFactory(upstreamFactory)
                    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR);
        } catch (Exception e) {
            Log.e(TAG, "Error initializing video cache", e);
            simpleCache = null;
            cacheDataSourceFactory = null;
        }
    }

    /**
     * Tạo ExoPlayer mới, đã sẵn sàng dùng với cache chung.
     */
    public static ExoPlayer createPlayer(@NonNull Context context) {
        initCache(context);
        return new ExoPlayer.Builder(context).build();
    }

    /**
     * Tạo MediaSource có dùng cache cho URL video.
     */
    public static MediaSource buildMediaSource(@NonNull Context context, @NonNull Uri uri) {
        initCache(context);

        DataSource.Factory factory;
        if (cacheDataSourceFactory != null) {
            factory = cacheDataSourceFactory;
        } else {
            factory = new DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true);
        }

        MediaItem mediaItem = MediaItem.fromUri(uri);
        return new ProgressiveMediaSource.Factory(factory).createMediaSource(mediaItem);
    }
}


