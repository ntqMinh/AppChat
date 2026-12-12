package vn.edu.course.chat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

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

    private DatabaseReference friendRef;
    private ValueEventListener friendListener;
    private DatabaseReference incomingReqRef;
    private ValueEventListener incomingReqListener;
    private DatabaseReference outgoingReqRef;
    private ValueEventListener outgoingReqListener;

    private boolean isFriend = false;
    private boolean hasIncomingRequest = false;
    private boolean hasOutgoingRequest = false;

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

        loadUser(userId);

        if (!userId.isEmpty() && !userId.equals(Utils.getUserId())) {
            updateFriendUI();
            observeFriendStatus();
        } else {
            binding.btnFriendAction.setVisibility(View.GONE);
            binding.btnSendMessage.setVisibility(View.GONE);
        }

        binding.btnSendMessage.setOnClickListener(v -> {
            Intent intent = new Intent(this, ChatActivity.class);
            intent.putExtra("isGroup", false);
            intent.putExtra("userId", userId);
            intent.putExtra("userName", userName);
            intent.putExtra("phoneNumber", phoneNumber);
            startActivity(intent);
            finish();
        });

        binding.btnFriendAction.setOnClickListener(v -> handleFriendAction());
    }

    private void observeFriendStatus() {
        String myUid = Utils.getUserId();
        DatabaseReference root = FirebaseDatabase.getInstance().getReference();

        friendRef = root.child("Friends").child(myUid).child(userId);
        friendListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                isFriend = Boolean.TRUE.equals(snapshot.getValue(Boolean.class));
                updateFriendUI();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        friendRef.addValueEventListener(friendListener);

        incomingReqRef = root.child("FriendRequests").child(myUid).child(userId);
        incomingReqListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                hasIncomingRequest = Boolean.TRUE.equals(snapshot.getValue(Boolean.class));
                updateFriendUI();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        incomingReqRef.addValueEventListener(incomingReqListener);

        outgoingReqRef = root.child("FriendRequests").child(userId).child(myUid);
        outgoingReqListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                hasOutgoingRequest = Boolean.TRUE.equals(snapshot.getValue(Boolean.class));
                updateFriendUI();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        outgoingReqRef.addValueEventListener(outgoingReqListener);
    }

    private void updateFriendUI() {
        binding.btnFriendAction.setVisibility(View.VISIBLE);
        if (isFriend) {
            binding.btnSendMessage.setVisibility(View.VISIBLE);
            binding.btnFriendAction.setText(getString(R.string.unfriend_btn));
        } else if (hasIncomingRequest) {
            binding.btnSendMessage.setVisibility(View.GONE);
            binding.btnFriendAction.setText(getString(R.string.accept_friend_btn));
        } else if (hasOutgoingRequest) {
            binding.btnSendMessage.setVisibility(View.GONE);
            binding.btnFriendAction.setText(getString(R.string.cancel_request_btn));
        } else {
            binding.btnSendMessage.setVisibility(View.GONE);
            binding.btnFriendAction.setText(getString(R.string.add_friend_btn));
        }
    }

    private void handleFriendAction() {
        String myUid = Utils.getUserId();
        if (myUid.isEmpty() || userId.isEmpty()) return;
        DatabaseReference root = FirebaseDatabase.getInstance().getReference();

        if (isFriend) {
            root.child("Friends").child(myUid).child(userId).removeValue();
            root.child("Friends").child(userId).child(myUid).removeValue();
            Toast.makeText(this, getString(R.string.unfriended_msg), Toast.LENGTH_SHORT).show();
        } else if (hasIncomingRequest) {
            root.child("Friends").child(myUid).child(userId).setValue(true);
            root.child("Friends").child(userId).child(myUid).setValue(true);
            root.child("FriendRequests").child(myUid).child(userId).removeValue();
            Toast.makeText(this, getString(R.string.friend_accepted), Toast.LENGTH_SHORT).show();
        } else if (hasOutgoingRequest) {
            root.child("FriendRequests").child(userId).child(myUid).removeValue();
            Toast.makeText(this, getString(R.string.request_cancelled_msg), Toast.LENGTH_SHORT).show();
        } else {
            root.child("FriendRequests").child(userId).child(myUid).setValue(true)
                    .addOnSuccessListener(unused ->
                            Toast.makeText(this, getString(R.string.request_sent_msg), Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e ->
                            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
        }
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (friendRef != null && friendListener != null) friendRef.removeEventListener(friendListener);
        if (incomingReqRef != null && incomingReqListener != null) incomingReqRef.removeEventListener(incomingReqListener);
        if (outgoingReqRef != null && outgoingReqListener != null) outgoingReqRef.removeEventListener(outgoingReqListener);
    }
}
