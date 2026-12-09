package vn.edu.course.chat;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Helper upload file lên Supabase Storage qua REST API (không cần Firebase Storage Blaze).
 */
public class SupabaseStorageHelper {

    public static final String SUPABASE_URL = "https://nklnytavzuvqiqlxaszm.supabase.co";
    public static final String SUPABASE_PUBLISHABLE_KEY = "sb_publishable_ovWBzFKDi8WMkbwfmrgPMQ_KzvO029F";
    public static final String BUCKET_NAME = "chat-media";
    public static final long MAX_FILE_SIZE_BYTES = 100L * 1024L * 1024L; // 100 MB

    private static final ExecutorService executor = Executors.newFixedThreadPool(2);
    private static Handler mainHandler;

    private static Handler getMainHandler() {
        if (mainHandler == null) {
            mainHandler = new Handler(Looper.getMainLooper());
        }
        return mainHandler;
    }

    public interface UploadCallback {
        void onSuccess(String publicUrl);
        void onError(String errorMessage);
    }

    public static class FileMetadata {
        public final String fileName;
        public final long fileSize;
        public final String mimeType;

        public FileMetadata(String fileName, long fileSize, String mimeType) {
            this.fileName = fileName;
            this.fileSize = fileSize;
            this.mimeType = mimeType;
        }
    }

    public static FileMetadata getFileMetadata(Context context, Uri uri) {
        ContentResolver resolver = context.getContentResolver();
        String name = "file_" + System.currentTimeMillis();
        long size = -1;
        String mimeType = resolver.getType(uri);
        if (mimeType == null || mimeType.isEmpty()) {
            mimeType = "application/octet-stream";
        }

        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (nameIndex != -1) {
                    String displayName = cursor.getString(nameIndex);
                    if (displayName != null && !displayName.trim().isEmpty()) {
                        name = displayName.trim();
                    }
                }
                if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex);
                }
            }
        } catch (Exception ignored) {
        }

        return new FileMetadata(name, size, mimeType);
    }

    public static void uploadFile(Context context, Uri fileUri, String storagePath, UploadCallback callback) {
        FileMetadata meta = getFileMetadata(context, fileUri);
        if (meta.fileSize > MAX_FILE_SIZE_BYTES) {
            getMainHandler().post(() -> callback.onError("FILE_TOO_LARGE"));
            return;
        }

        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                String encodedPath = encodeStoragePath(storagePath);
                String uploadEndpoint = SUPABASE_URL + "/storage/v1/object/" + BUCKET_NAME + "/" + encodedPath;

                URL url = new URL(uploadEndpoint);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(60000);
                conn.setRequestProperty("apikey", SUPABASE_PUBLISHABLE_KEY);
                conn.setRequestProperty("Authorization", "Bearer " + SUPABASE_PUBLISHABLE_KEY);
                conn.setRequestProperty("Content-Type", meta.mimeType);
                conn.setRequestProperty("x-upsert", "true");
                if (meta.fileSize > 0) {
                    conn.setFixedLengthStreamingMode(meta.fileSize);
                } else {
                    conn.setChunkedStreamingMode(8192);
                }

                try (InputStream in = context.getContentResolver().openInputStream(fileUri);
                     OutputStream out = conn.getOutputStream()) {
                    if (in == null) {
                        throw new IOException("Cannot open input stream for URI");
                    }
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    long totalRead = 0;
                    while ((bytesRead = in.read(buffer)) != -1) {
                        totalRead += bytesRead;
                        if (totalRead > MAX_FILE_SIZE_BYTES) {
                            throw new IOException("FILE_TOO_LARGE");
                        }
                        out.write(buffer, 0, bytesRead);
                    }
                    out.flush();
                }

                int responseCode = conn.getResponseCode();
                if (responseCode >= 200 && responseCode < 300) {
                    String publicUrl = SUPABASE_URL + "/storage/v1/object/public/" + BUCKET_NAME + "/" + encodedPath;
                    getMainHandler().post(() -> callback.onSuccess(publicUrl));
                } else {
                    String errBody = readStream(conn.getErrorStream());
                    getMainHandler().post(() -> callback.onError("HTTP " + responseCode + ": " + errBody));
                }
            } catch (Exception e) {
                String msg = e.getMessage() != null ? e.getMessage() : "Upload failed";
                getMainHandler().post(() -> callback.onError(msg));
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    public static String encodeStoragePath(String path) {
        String[] parts = path.split("/");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append("/");
            try {
                sb.append(URLEncoder.encode(parts[i], StandardCharsets.UTF_8.name()).replace("+", "%20"));
            } catch (Exception e) {
                sb.append(parts[i]);
            }
        }
        return sb.toString();
    }

    public static String formatFileSize(long bytes) {
        if (bytes <= 0) return "";
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(java.util.Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        return String.format(java.util.Locale.US, "%.1f MB", mb);
    }

    private static String readStream(InputStream stream) {
        if (stream == null) return "";
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[1024];
            int len;
            while ((len = stream.read(buf)) != -1) {
                baos.write(buf, 0, len);
            }
            return baos.toString(StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return "";
        }
    }
}
