package vn.edu.course.chat.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import vn.edu.course.chat.Utils;
import vn.edu.course.chat.activities.CreateGroupActivity;
import vn.edu.course.chat.adapters.RecentChatAdapter;
import vn.edu.course.chat.databinding.FragmentChatBinding;
import vn.edu.course.chat.models.ChatRoomModel;

public class ChatFragment extends Fragment {

    private FragmentChatBinding binding;
    private RecentChatAdapter adapter;
    private Query chatRoomsQuery;
    private ValueEventListener chatRoomsListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentChatBinding.inflate(inflater, container, false);

        adapter = new RecentChatAdapter();
        binding.recentChats.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recentChats.setAdapter(adapter);

        binding.fabCreateGroup.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CreateGroupActivity.class)));

        loadRecentChats();
        return binding.getRoot();
    }

    private void loadRecentChats() {
        String currentUserId = Utils.getUserId();
        if (currentUserId.isEmpty()) return;

        chatRoomsQuery = FirebaseDatabase.getInstance()
                .getReference("ChatRoom")
                .orderByChild("lastMessageTimeStamp");

        chatRoomsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (binding == null) return;
                List<ChatRoomModel> rooms = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    ChatRoomModel room = child.getValue(ChatRoomModel.class);
                    if (room != null && room.getUserIds() != null
                            && room.getUserIds().contains(currentUserId)) {
                        rooms.add(room);
                    }
                }
                Collections.reverse(rooms);
                adapter.submitList(rooms);
                binding.tvEmptyChats.setVisibility(rooms.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Keep UI unchanged on cancellation
            }
        };

        chatRoomsQuery.addValueEventListener(chatRoomsListener);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (chatRoomsQuery != null && chatRoomsListener != null) {
            chatRoomsQuery.removeEventListener(chatRoomsListener);
        }
        binding = null;
    }
}
