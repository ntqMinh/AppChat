package vn.edu.course.chat.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import vn.edu.course.chat.ImageLoader;
import vn.edu.course.chat.R;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.databinding.ActivityGroupInfoBinding;
import vn.edu.course.chat.models.ChatRoomModel;
import vn.edu.course.chat.models.Users;

public class GroupInfoActivity extends AppCompatActivity {

    private ActivityGroupInfoBinding binding;
    private String chatRoomId = "";
    private ChatRoomModel currentRoom;
    private final List<Users> memberUsers = new ArrayList<>();
    private final List<String> lastLoadedIds = new ArrayList<>();
    private String lastAdminId = "";
    private MemberListAdapter adapter;
    private DatabaseReference roomRef;
    private ValueEventListener roomListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityGroupInfoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        chatRoomId = getIntent().getStringExtra("chatRoomId");
        if (chatRoomId == null) chatRoomId = "";

        adapter = new MemberListAdapter();
        binding.rvMembers.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMembers.setAdapter(adapter);

        binding.btnAddMember.setOnClickListener(v -> showAddMemberDialog());
        binding.btnDisbandOrLeave.setOnClickListener(v -> handleDisbandOrLeave());

        observeRoom();
    }

    private void observeRoom() {
        if (chatRoomId.isEmpty()) return;
        roomRef = FirebaseDatabase.getInstance().getReference("ChatRoom").child(chatRoomId);
        roomListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    Toast.makeText(GroupInfoActivity.this,
                            getString(R.string.group_disbanded_msg), Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                currentRoom = snapshot.getValue(ChatRoomModel.class);
                if (currentRoom == null) return;

                String gName = currentRoom.getGroupName() != null && !currentRoom.getGroupName().isEmpty()
                        ? currentRoom.getGroupName()
                        : getString(R.string.group_chat_default);
                binding.tvGroupName.setText(gName);

                List<String> ids = currentRoom.getUserIds() != null ? currentRoom.getUserIds() : new ArrayList<>();
                binding.tvMemberCount.setText(getString(R.string.member_count_fmt, ids.size()));

                String adminId = currentRoom.getAdminId();
                if ((adminId == null || adminId.isEmpty()) && !ids.isEmpty()) {
                    adminId = ids.get(0);
                    currentRoom.setAdminId(adminId);
                    roomRef.child("adminId").setValue(adminId);
                }

                boolean isAdmin = Utils.getUserId().equals(adminId);
                binding.btnAddMember.setVisibility(View.VISIBLE);
                binding.btnDisbandOrLeave.setText(isAdmin
                        ? getString(R.string.disband_group_btn)
                        : getString(R.string.leave_group_btn));

                if (!ids.equals(lastLoadedIds) || !adminId.equals(lastAdminId)) {
                    lastLoadedIds.clear();
                    lastLoadedIds.addAll(ids);
                    lastAdminId = adminId;
                    loadMemberDetails(ids);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        roomRef.addValueEventListener(roomListener);
    }

    private void loadMemberDetails(List<String> userIds) {
        FirebaseDatabase.getInstance()
                .getReference("AllUsers")
                .child("Users")
                .get()
                .addOnSuccessListener(snapshot -> {
                    memberUsers.clear();
                    Set<String> idSet = new HashSet<>(userIds);
                    for (DataSnapshot child : snapshot.getChildren()) {
                        Users u = child.getValue(Users.class);
                        if (u != null && u.getUid() != null && idSet.contains(u.getUid())) {
                            memberUsers.add(u);
                        }
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    private void showAddMemberDialog() {
        if (currentRoom == null) return;
        String myUid = Utils.getUserId();
        List<String> currentIds = currentRoom.getUserIds() != null
                ? new ArrayList<>(currentRoom.getUserIds())
                : new ArrayList<>();
        Set<String> existingIds = new HashSet<>(currentIds);

        FirebaseDatabase.getInstance()
                .getReference("Friends")
                .child(myUid)
                .get()
                .addOnSuccessListener(friendSnap -> {
                    Set<String> myFriendIds = new HashSet<>();
                    for (DataSnapshot c : friendSnap.getChildren()) {
                        if (Boolean.TRUE.equals(c.getValue(Boolean.class))) {
                            myFriendIds.add(c.getKey());
                        }
                    }

                    FirebaseDatabase.getInstance()
                            .getReference("AllUsers")
                            .child("Users")
                            .get()
                            .addOnSuccessListener(usersSnap -> {
                                List<Users> candidates = new ArrayList<>();
                                List<String> labels = new ArrayList<>();
                                for (DataSnapshot child : usersSnap.getChildren()) {
                                    Users u = child.getValue(Users.class);
                                    if (u != null && u.getUid() != null
                                            && myFriendIds.contains(u.getUid())
                                            && !existingIds.contains(u.getUid())) {
                                        candidates.add(u);
                                        String name = u.getUserName() != null ? u.getUserName() : "User";
                                        String phone = u.getPhoneNumber() != null ? u.getPhoneNumber() : "";
                                        labels.add(name + " (" + phone + ")");
                                    }
                                }
                                if (candidates.isEmpty()) {
                                    Toast.makeText(this, getString(R.string.no_friends_to_add), Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                new AlertDialog.Builder(this)
                                        .setTitle(getString(R.string.add_member_btn))
                                        .setItems(labels.toArray(new String[0]), (d, which) -> {
                                            Users picked = candidates.get(which);
                                            ArrayList<String> updated = new ArrayList<>(currentIds);
                                            if (!updated.contains(picked.getUid())) {
                                                updated.add(picked.getUid());
                                            }
                                            roomRef.child("userIds").setValue(updated)
                                                    .addOnSuccessListener(unused -> {
                                                        roomRef.child("lastMessageTimeStamp")
                                                                .setValue(System.currentTimeMillis());
                                                        Toast.makeText(this, getString(R.string.member_added), Toast.LENGTH_SHORT).show();
                                                    })
                                                    .addOnFailureListener(e ->
                                                            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
                                        })
                                        .show();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void showMemberOptions(Users member) {
        if (currentRoom == null) return;
        String myUid = Utils.getUserId();
        boolean isAdmin = myUid.equals(currentRoom.getAdminId());
        if (!isAdmin || myUid.equals(member.getUid())) return;

        String[] opts = {
                getString(R.string.make_admin_option),
                getString(R.string.remove_member_option)
        };
        new AlertDialog.Builder(this)
                .setTitle(member.getUserName())
                .setItems(opts, (d, which) -> {
                    if (which == 0) {
                        roomRef.child("adminId").setValue(member.getUid());
                        Toast.makeText(this, getString(R.string.admin_transferred), Toast.LENGTH_SHORT).show();
                    } else {
                        ArrayList<String> updated = new ArrayList<>();
                        if (currentRoom.getUserIds() != null) {
                            for (String id : currentRoom.getUserIds()) {
                                if (!id.equals(member.getUid())) {
                                    updated.add(id);
                                }
                            }
                        }
                        roomRef.child("userIds").setValue(updated);
                        Toast.makeText(this, getString(R.string.member_removed), Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void handleDisbandOrLeave() {
        if (currentRoom == null) return;
        String myUid = Utils.getUserId();
        boolean isAdmin = myUid.equals(currentRoom.getAdminId());

        if (isAdmin) {
            new AlertDialog.Builder(this)
                    .setTitle(getString(R.string.disband_group_btn))
                    .setMessage(getString(R.string.disband_confirm))
                    .setPositiveButton(getString(R.string.disband_group_btn), (d, w) -> {
                        roomRef.removeValue().addOnSuccessListener(unused -> {
                            setResult(RESULT_OK);
                            finish();
                        });
                    })
                    .setNegativeButton(getString(R.string.cancel), null)
                    .show();
        } else {
            ArrayList<String> updated = new ArrayList<>();
            if (currentRoom.getUserIds() != null) {
                for (String id : currentRoom.getUserIds()) {
                    if (!id.equals(myUid)) {
                        updated.add(id);
                    }
                }
            }
            roomRef.child("userIds").setValue(updated).addOnSuccessListener(unused -> {
                setResult(RESULT_OK);
                finish();
            });
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (roomRef != null && roomListener != null) {
            roomRef.removeEventListener(roomListener);
        }
    }

    private class MemberListAdapter extends RecyclerView.Adapter<MemberListAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.search_user_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Users u = memberUsers.get(position);
            boolean isMemberAdmin = currentRoom != null && u.getUid() != null
                    && u.getUid().equals(currentRoom.getAdminId());
            String name = u.getUserName() != null ? u.getUserName() : "User";
            if (isMemberAdmin) {
                name = name + " (" + getString(R.string.group_admin_label) + ")";
            }
            holder.userName.setText(name);
            String phone = u.getPhoneNumber() != null ? u.getPhoneNumber() : "";
            String displayPhone = phone.startsWith("0") ? phone.substring(1) : phone;
            holder.userNumber.setText("+84 " + displayPhone);
            ImageLoader.load(holder.avatar, u.getAvatarUrl(), R.drawable.ic_person);

            holder.itemView.setOnClickListener(v -> showMemberOptions(u));
        }

        @Override
        public int getItemCount() {
            return memberUsers.size();
        }

        class VH extends RecyclerView.ViewHolder {
            ImageView avatar;
            TextView userName;
            TextView userNumber;

            VH(@NonNull View itemView) {
                super(itemView);
                avatar = itemView.findViewById(R.id.iv_avatar);
                userName = itemView.findViewById(R.id.user_name);
                userNumber = itemView.findViewById(R.id.user_number);
            }
        }
    }
}
