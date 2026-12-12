package vn.edu.course.chat;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tải và cache ảnh từ URL (avatar, ảnh tin nhắn) không cần thư viện ngoài.
 */
public class ImageLoader {

    private static final int CACHE_SIZE = 20 * 1024 * 1024; // 20 MB
    private static final LruCache<String, Bitmap> memoryCache = new LruCache<String, Bitmap>(CACHE_SIZE) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private static final ExecutorService executor = Executors.newFixedThreadPool(4);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static void load(ImageView imageView, String url, int placeholderResId) {
        if (url == null || url.trim().isEmpty()) {
            imageView.setTag(null);
            imageView.setImageResource(placeholderResId);
            return;
        }

        Bitmap cached = memoryCache.get(url);
        if (cached != null) {
            imageView.setTag(url);
            imageView.setImageBitmap(cached);
            return;
        }

        Object currentTag = imageView.getTag();
        if (!url.equals(currentTag)) {
            imageView.setTag(url);
            imageView.setImageResource(placeholderResId);
        }

        executor.execute(() -> {
            Bitmap bmp = downloadBitmap(url);
            if (bmp != null) {
                memoryCache.put(url, bmp);
                mainHandler.post(() -> {
                    Object tag = imageView.getTag();
                    if (url.equals(tag)) {
                        imageView.setImageBitmap(bmp);
                    }
                });
            }
        });
    }

    public static void invalidate(String url) {
        if (url != null) {
            memoryCache.remove(url);
        }
    }

    private static Bitmap downloadBitmap(String imageUrl) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(imageUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setDoInput(true);
            conn.connect();
            try (InputStream is = conn.getInputStream()) {
                return BitmapFactory.decodeStream(is);
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
