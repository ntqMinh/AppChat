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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import vn.edu.course.chat.ImageLoader;
import vn.edu.course.chat.R;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.activities.ChatActivity;
import vn.edu.course.chat.activities.UserProfileActivity;
import vn.edu.course.chat.models.Users;

public class SearchUserAdapter extends RecyclerView.Adapter<SearchUserAdapter.UserViewHolder> {

    private final List<Users> users = new ArrayList<>();
    private final Set<String> friendIds = new HashSet<>();

    public void submitList(List<Users> list, Set<String> friends) {
        users.clear();
        users.addAll(list);
        friendIds.clear();
        if (friends != null) {
            friendIds.addAll(friends);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.search_user_row, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        Users model = users.get(position);
        String phone = model.getPhoneNumber() != null ? model.getPhoneNumber() : "";
        String displayPhone = phone.startsWith("0") ? phone.substring(1) : phone;
        holder.userNumber.setText("+84 " + displayPhone);

        boolean isSelf = model.getUid() != null && model.getUid().equals(Utils.getUserId());
        boolean isFriend = model.getUid() != null && friendIds.contains(model.getUid());

        if (isSelf) {
            holder.userName.setText(model.getUserName() + " (You)");
        } else {
            holder.userName.setText(model.getUserName());
        }

        ImageLoader.load(holder.avatar, model.getAvatarUrl(), R.drawable.ic_person);

        holder.avatar.setOnClickListener(v -> openProfile(v.getContext(), model));

        holder.itemView.setOnClickListener(v -> {
            Context context = v.getContext();
            if (isFriend || isSelf) {
                Intent intent = new Intent(context, ChatActivity.class);
                intent.putExtra("isGroup", false);
                intent.putExtra("userId", model.getUid());
                intent.putExtra("userName", model.getUserName());
                intent.putExtra("phoneNumber", model.getPhoneNumber());
                context.startActivity(intent);
            } else {
                openProfile(context, model);
            }
        });
    }

    private void openProfile(Context context, Users model) {
        Intent intent = new Intent(context, UserProfileActivity.class);
        intent.putExtra("userId", model.getUid());
        context.startActivity(intent);
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    public static class UserViewHolder extends RecyclerView.ViewHolder {
        ImageView avatar;
        TextView userName;
        TextView userNumber;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.iv_avatar);
            userName = itemView.findViewById(R.id.user_name);
            userNumber = itemView.findViewById(R.id.user_number);
        }
    }
}
