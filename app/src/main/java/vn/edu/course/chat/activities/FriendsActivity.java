package vn.edu.course.chat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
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
import vn.edu.course.chat.databinding.ActivityFriendsBinding;
import vn.edu.course.chat.models.Users;

public class FriendsActivity extends AppCompatActivity {

    private ActivityFriendsBinding binding;
    private final List<Users> requestUsers = new ArrayList<>();
    private final List<Users> friendUsers = new ArrayList<>();
    private RequestAdapter requestAdapter;
    private FriendAdapter friendAdapter;

    private DatabaseReference requestsRef;
    private ValueEventListener requestsListener;
    private DatabaseReference friendsRef;
    private ValueEventListener friendsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityFriendsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        requestAdapter = new RequestAdapter();
        binding.rvRequests.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRequests.setAdapter(requestAdapter);

        friendAdapter = new FriendAdapter();
        binding.rvFriends.setLayoutManager(new LinearLayoutManager(this));
        binding.rvFriends.setAdapter(friendAdapter);

        observeRequestsAndFriends();
    }

    private void observeRequestsAndFriends() {
        String myUid = Utils.getUserId();
        if (myUid.isEmpty()) return;

        requestsRef = FirebaseDatabase.getInstance().getReference("FriendRequests").child(myUid);
        requestsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Set<String> ids = new HashSet<>();
                for (DataSnapshot c : snapshot.getChildren()) {
                    if (Boolean.TRUE.equals(c.getValue(Boolean.class))) {
                        ids.add(c.getKey());
                    }
                }
                loadUsersForIds(ids, requestUsers, () -> {
                    requestAdapter.notifyDataSetChanged();
                    binding.tvNoRequests.setVisibility(requestUsers.isEmpty() ? View.VISIBLE : View.GONE);
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        requestsRef.addValueEventListener(requestsListener);

        friendsRef = FirebaseDatabase.getInstance().getReference("Friends").child(myUid);
        friendsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Set<String> ids = new HashSet<>();
                for (DataSnapshot c : snapshot.getChildren()) {
                    if (Boolean.TRUE.equals(c.getValue(Boolean.class))) {
                        ids.add(c.getKey());
                    }
                }
                loadUsersForIds(ids, friendUsers, () -> {
                    friendAdapter.notifyDataSetChanged();
                    binding.tvFriendsHeader.setText(getString(R.string.friends_count_header, friendUsers.size()));
                    binding.tvNoFriends.setVisibility(friendUsers.isEmpty() ? View.VISIBLE : View.GONE);
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        friendsRef.addValueEventListener(friendsListener);
    }

    private void loadUsersForIds(Set<String> ids, List<Users> target, Runnable onDone) {
        if (ids.isEmpty()) {
            target.clear();
            onDone.run();
            return;
        }
        FirebaseDatabase.getInstance()
                .getReference("AllUsers")
                .child("Users")
                .get()
                .addOnSuccessListener(snapshot -> {
                    target.clear();
                    for (DataSnapshot child : snapshot.getChildren()) {
                        Users u = child.getValue(Users.class);
                        if (u != null && u.getUid() != null && ids.contains(u.getUid())) {
                            target.add(u);
                        }
                    }
                    onDone.run();
                });
    }

    private void acceptRequest(Users sender) {
        String myUid = Utils.getUserId();
        DatabaseReference root = FirebaseDatabase.getInstance().getReference();
        root.child("Friends").child(myUid).child(sender.getUid()).setValue(true);
        root.child("Friends").child(sender.getUid()).child(myUid).setValue(true);
        root.child("FriendRequests").child(myUid).child(sender.getUid()).removeValue();
        Toast.makeText(this, getString(R.string.friend_accepted), Toast.LENGTH_SHORT).show();
    }

    private void declineRequest(Users sender) {
        String myUid = Utils.getUserId();
        FirebaseDatabase.getInstance()
                .getReference("FriendRequests")
                .child(myUid)
                .child(sender.getUid())
                .removeValue();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (requestsRef != null && requestsListener != null) {
            requestsRef.removeEventListener(requestsListener);
        }
        if (friendsRef != null && friendsListener != null) {
            friendsRef.removeEventListener(friendsListener);
        }
    }

    private class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.friend_request_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Users u = requestUsers.get(position);
            holder.userName.setText(u.getUserName());
            String phone = u.getPhoneNumber() != null ? u.getPhoneNumber() : "";
            String displayPhone = phone.startsWith("0") ? phone.substring(1) : phone;
            holder.userNumber.setText("+84 " + displayPhone);
            ImageLoader.load(holder.avatar, u.getAvatarUrl(), R.drawable.ic_person);
            holder.btnAccept.setOnClickListener(v -> acceptRequest(u));
            holder.btnDecline.setOnClickListener(v -> declineRequest(u));
        }

        @Override
        public int getItemCount() {
            return requestUsers.size();
        }

        class VH extends RecyclerView.ViewHolder {
            ImageView avatar;
            TextView userName, userNumber;
            MaterialButton btnAccept, btnDecline;

            VH(@NonNull View itemView) {
                super(itemView);
                avatar = itemView.findViewById(R.id.iv_avatar);
                userName = itemView.findViewById(R.id.user_name);
                userNumber = itemView.findViewById(R.id.user_number);
                btnAccept = itemView.findViewById(R.id.btn_accept);
                btnDecline = itemView.findViewById(R.id.btn_decline);
            }
        }
    }

    private class FriendAdapter extends RecyclerView.Adapter<FriendAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.search_user_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Users u = friendUsers.get(position);
            holder.userName.setText(u.getUserName());
            String phone = u.getPhoneNumber() != null ? u.getPhoneNumber() : "";
            String displayPhone = phone.startsWith("0") ? phone.substring(1) : phone;
            holder.userNumber.setText("+84 " + displayPhone);
            ImageLoader.load(holder.avatar, u.getAvatarUrl(), R.drawable.ic_person);

            holder.avatar.setOnClickListener(v -> {
                Intent intent = new Intent(FriendsActivity.this, UserProfileActivity.class);
                intent.putExtra("userId", u.getUid());
                startActivity(intent);
            });
            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(FriendsActivity.this, ChatActivity.class);
                intent.putExtra("isGroup", false);
                intent.putExtra("userId", u.getUid());
                intent.putExtra("userName", u.getUserName());
                intent.putExtra("phoneNumber", u.getPhoneNumber());
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return friendUsers.size();
        }

        class VH extends RecyclerView.ViewHolder {
            ImageView avatar;
            TextView userName, userNumber;

            VH(@NonNull View itemView) {
                super(itemView);
                avatar = itemView.findViewById(R.id.iv_avatar);
                userName = itemView.findViewById(R.id.user_name);
                userNumber = itemView.findViewById(R.id.user_number);
            }
        }
    }
}
