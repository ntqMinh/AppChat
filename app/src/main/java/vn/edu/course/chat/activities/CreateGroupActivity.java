package vn.edu.course.chat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

import vn.edu.course.chat.R;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.adapters.GroupMemberAdapter;
import vn.edu.course.chat.databinding.ActivityCreateGroupBinding;
import vn.edu.course.chat.models.ChatRoomModel;
import vn.edu.course.chat.models.Users;

public class CreateGroupActivity extends AppCompatActivity {

    private static final String KEY_SELECTED_IDS = "selected_ids";
    private ActivityCreateGroupBinding binding;
    private GroupMemberAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityCreateGroupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        adapter = new GroupMemberAdapter();
        if (savedInstanceState != null) {
            ArrayList<String> restored = savedInstanceState.getStringArrayList(KEY_SELECTED_IDS);
            adapter.setSelectedUserIds(restored);
        }
        binding.memberList.setLayoutManager(new LinearLayoutManager(this));
        binding.memberList.setAdapter(adapter);

        loadAllUsers();

        binding.btnCreateGroup.setOnClickListener(v -> createGroup());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (adapter != null) {
            outState.putStringArrayList(KEY_SELECTED_IDS, adapter.getSelectedUserIds());
        }
    }

    private void loadAllUsers() {
        String currentUserId = Utils.getUserId();
        FirebaseDatabase.getInstance()
                .getReference("Friends")
                .child(currentUserId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot friendSnap) {
                        java.util.Set<String> friendIds = new java.util.HashSet<>();
                        for (DataSnapshot c : friendSnap.getChildren()) {
                            if (Boolean.TRUE.equals(c.getValue(Boolean.class))) {
                                friendIds.add(c.getKey());
                            }
                        }

                        FirebaseDatabase.getInstance()
                                .getReference("AllUsers")
                                .child("Users")
                                .addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override
                                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                                        List<Users> list = new ArrayList<>();
                                        for (DataSnapshot child : snapshot.getChildren()) {
                                            Users user = child.getValue(Users.class);
                                            if (user != null && user.getUid() != null
                                                    && friendIds.contains(user.getUid())) {
                                                list.add(user);
                                            }
                                        }
                                        adapter.submitList(list);
                                        if (list.isEmpty()) {
                                            Toast.makeText(CreateGroupActivity.this,
                                                    getString(R.string.no_friends_for_group), Toast.LENGTH_LONG).show();
                                        }
                                    }

                                    @Override
                                    public void onCancelled(@NonNull DatabaseError error) {
                                        Toast.makeText(CreateGroupActivity.this,
                                                "Failed to load users", Toast.LENGTH_SHORT).show();
                                    }
                                });
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(CreateGroupActivity.this,
                                "Failed to load friends", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void createGroup() {
        String groupName = binding.etGroupName.getText() != null
                ? binding.etGroupName.getText().toString().trim()
                : "";
        if (groupName.isEmpty()) {
            binding.etGroupName.setError("Please enter a group name");
            return;
        }

        ArrayList<String> selected = adapter.getSelectedUserIds();
        if (selected.isEmpty()) {
            Toast.makeText(this, "Please select at least 1 member", Toast.LENGTH_SHORT).show();
            return;
        }

        String currentUserId = Utils.getUserId();
        ArrayList<String> memberIds = new ArrayList<>();
        memberIds.add(currentUserId);
        memberIds.addAll(selected);

        DatabaseReference chatRoomRef = FirebaseDatabase.getInstance().getReference("ChatRoom");
        String groupId = chatRoomRef.push().getKey();
        if (groupId == null) {
            Toast.makeText(this, "Could not create group", Toast.LENGTH_SHORT).show();
            return;
        }

        ChatRoomModel groupRoom = new ChatRoomModel(
                groupId,
                memberIds,
                System.currentTimeMillis(),
                currentUserId,
                "Group created",
                true,
                groupName
        );
        groupRoom.setAdminId(currentUserId);

        chatRoomRef.child(groupId).setValue(groupRoom).addOnSuccessListener(unused -> {
            Intent intent = new Intent(CreateGroupActivity.this, ChatActivity.class);
            intent.putExtra("isGroup", true);
            intent.putExtra("chatRoomId", groupId);
            intent.putExtra("groupName", groupName);
            startActivity(intent);
            finish();
        }).addOnFailureListener(e ->
                Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
