package vn.edu.course.chat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class Utils {

    private static FirebaseAuth firebaseAuthInstance = null;

    public static FirebaseAuth getFirebaseAuthInstance() {
        if (firebaseAuthInstance == null) {
            firebaseAuthInstance = FirebaseAuth.getInstance();
        }
        return firebaseAuthInstance;
    }

    public static String getUserId() {
        FirebaseUser user = getFirebaseAuthInstance().getCurrentUser();
        return user != null ? user.getUid() : "";
    }

    /**
     * Tạo ID phòng chat 1-1 cố định giữa hai người dùng (không phụ thuộc thứ tự).
     */
    public static String getChatRoomId(String u1, String u2) {
        if (u1 == null) u1 = "";
        if (u2 == null) u2 = "";
        if (u1.compareTo(u2) < 0) {
            return u1 + "_" + u2;
        } else {
            return u2 + "_" + u1;
        }
    }

    /**
     * Bỏ khoảng trắng, dấu gạch, ngoặc, dấu chấm. Đổi "+84" đầu số thành "0".
     * Ví dụ: "091 234 5678" -> "0912345678", "+84 912 345 678" -> "0912345678".
     */
    public static String normalizePhoneNumber(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceAll("[^\\d+]", "");
        if (cleaned.startsWith("+84")) {
            cleaned = "0" + cleaned.substring(3);
        } else if (cleaned.startsWith("84") && cleaned.length() >= 11) {
            cleaned = "0" + cleaned.substring(2);
        }
        return cleaned.replaceAll("\\D", "");
    }

    /**
     * Hiển thị số điện thoại (+84 ...) nếu có, ngược lại hiển thị email.
     */
    public static String formatContactInfo(String phone, String email) {
        if (phone != null && !phone.trim().isEmpty()) {
            String display = phone.startsWith("0") ? phone.substring(1) : phone;
            return "+84 " + display;
        }
        return email != null ? email : "";
    }

    /**
     * Định dạng thời gian hiển thị cho danh sách chat gần đây.
     */
    public static String formatTimestamp(long timestampMillis) {
        if (timestampMillis <= 0) return "";
        Calendar now = Calendar.getInstance();
        Calendar msgTime = Calendar.getInstance();
        msgTime.setTimeInMillis(timestampMillis);

        boolean sameDay = now.get(Calendar.YEAR) == msgTime.get(Calendar.YEAR)
                && now.get(Calendar.DAY_OF_YEAR) == msgTime.get(Calendar.DAY_OF_YEAR);

        SimpleDateFormat sdf = sameDay
                ? new SimpleDateFormat("HH:mm", Locale.getDefault())
                : new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestampMillis));
    }
}
