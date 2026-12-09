package vn.edu.course.chat.adapters;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.course.chat.ImageLoader;
import vn.edu.course.chat.R;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.activities.ChatActivity;
import vn.edu.course.chat.models.ChatRoomModel;
import vn.edu.course.chat.models.Users;

public class RecentChatAdapter extends RecyclerView.Adapter<RecentChatAdapter.RecentChatViewHolder> {

    private final List<ChatRoomModel> chatRooms = new ArrayList<>();
    private final Map<String, Users> userCache = new HashMap<>();

    public void submitList(List<ChatRoomModel> rooms) {
        chatRooms.clear();
        chatRooms.addAll(rooms);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RecentChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.recent_user_row, parent, false);
        return new RecentChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecentChatViewHolder holder, int position) {
        ChatRoomModel room = chatRooms.get(position);
        String currentUserId = Utils.getUserId();

        String lastMsg = room.getLastMessage();
        if (lastMsg == null || lastMsg.isEmpty()) {
            holder.lastText.setText("No messages yet");
        } else {
            boolean isMe = currentUserId.equals(room.getLastMessageSenderId());
            holder.lastText.setText(isMe ? "You: " + lastMsg : lastMsg);
        }

        holder.time.setText(Utils.formatTimestamp(room.getLastMessageTimeStamp()));

        if (room.isGroup()) {
            String groupTitle = room.getGroupName() != null && !room.getGroupName().isEmpty()
                    ? room.getGroupName()
                    : "Group Chat";
            holder.userName.setText("[Group] " + groupTitle);
            holder.avatar.setImageResource(R.drawable.ic_chat);
            holder.itemView.setOnClickListener(v -> {
                Context context = v.getContext();
                Intent intent = new Intent(context, ChatActivity.class);
                intent.putExtra("isGroup", true);
                intent.putExtra("chatRoomId", room.getChatRoomId());
                intent.putExtra("groupName", groupTitle);
                context.startActivity(intent);
            });
        } else {
            String otherUserId = findOtherUserId(room.getUserIds(), currentUserId);
            if (otherUserId.isEmpty()) {
                holder.userName.setText("Unknown User");
                holder.itemView.setOnClickListener(null);
                return;
            }

            Users cached = userCache.get(otherUserId);
            if (cached != null) {
                bindOtherUser(holder, cached);
            } else {
                holder.userName.setText("Loading...");
                holder.itemView.setOnClickListener(null);
                FirebaseDatabase.getInstance()
                        .getReference("AllUsers")
                        .child("Users")
                        .child(otherUserId)
                        .get()
                        .addOnSuccessListener(snapshot -> {
                            Users user = snapshot.getValue(Users.class);
                            if (user != null) {
                                userCache.put(otherUserId, user);
                                int pos = holder.getBindingAdapterPosition();
                                if (pos != RecyclerView.NO_POSITION) {
                                    bindOtherUser(holder, user);
                                }
                            } else {
                                holder.userName.setText("Unknown User");
                            }
                        });
            }
        }
    }

    private void bindOtherUser(RecentChatViewHolder holder, Users user) {
        holder.userName.setText(user.getUserName() != null ? user.getUserName() : "User");
        ImageLoader.load(holder.avatar, user.getAvatarUrl(), R.drawable.ic_person);
        holder.itemView.setOnClickListener(v -> {
            Context context = v.getContext();
            Intent intent = new Intent(context, ChatActivity.class);
            intent.putExtra("isGroup", false);
            intent.putExtra("userId", user.getUid());
            intent.putExtra("userName", user.getUserName());
            intent.putExtra("phoneNumber", user.getPhoneNumber());
            context.startActivity(intent);
        });
    }

    private String findOtherUserId(List<String> userIds, String currentUserId) {
        if (userIds == null) return "";
        for (String id : userIds) {
            if (id != null && !id.equals(currentUserId)) {
                return id;
            }
        }
        return currentUserId;
    }

    @Override
    public int getItemCount() {
        return chatRooms.size();
    }

    public static class RecentChatViewHolder extends RecyclerView.ViewHolder {
        ImageView avatar;
        TextView userName;
        TextView lastText;
        TextView time;

        public RecentChatViewHolder(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.iv_avatar);
            userName = itemView.findViewById(R.id.user_name);
            lastText = itemView.findViewById(R.id.lastText);
            time = itemView.findViewById(R.id.time);
        }
    }
}
