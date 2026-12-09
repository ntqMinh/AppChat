package vn.edu.course.chat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.database.FirebaseDatabase;

import vn.edu.course.chat.ImageLoader;
import vn.edu.course.chat.R;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.databinding.ActivityUserProfileBinding;
import vn.edu.course.chat.models.Users;

public class UserProfileActivity extends AppCompatActivity {

    private ActivityUserProfileBinding binding;
    private String userId = "";
    private String userName = "";
    private String phoneNumber = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityUserProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        userId = getIntent().getStringExtra("userId");
        if (userId == null) userId = "";

        if (userId.equals(Utils.getUserId())) {
            binding.btnSendMessage.setVisibility(View.GONE);
        }

        loadUser(userId);

        binding.btnSendMessage.setOnClickListener(v -> {
            Intent intent = new Intent(this, ChatActivity.class);
            intent.putExtra("isGroup", false);
            intent.putExtra("userId", userId);
            intent.putExtra("userName", userName);
            intent.putExtra("phoneNumber", phoneNumber);
            startActivity(intent);
            finish();
        });
    }

    private void loadUser(String uid) {
        if (uid.isEmpty()) return;
        FirebaseDatabase.getInstance()
                .getReference("AllUsers")
                .child("Users")
                .child(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    Users user = snapshot.getValue(Users.class);
                    if (user != null) {
                        userName = user.getUserName() != null ? user.getUserName() : "";
                        phoneNumber = user.getPhoneNumber() != null ? user.getPhoneNumber() : "";
                        binding.tvUserName.setText(userName);
                        String display = phoneNumber.startsWith("0") ? phoneNumber.substring(1) : phoneNumber;
                        binding.tvPhoneNumber.setText("+84 " + display);
                        ImageLoader.load(binding.ivAvatar, user.getAvatarUrl(), R.drawable.ic_person);
                    }
                });
    }
}
