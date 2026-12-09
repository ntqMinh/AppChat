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

import com.firebase.ui.database.FirebaseRecyclerAdapter;
import com.firebase.ui.database.FirebaseRecyclerOptions;

import vn.edu.course.chat.ImageLoader;
import vn.edu.course.chat.R;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.activities.ChatActivity;
import vn.edu.course.chat.activities.UserProfileActivity;
import vn.edu.course.chat.models.Users;

public class SearchUserAdapter extends FirebaseRecyclerAdapter<Users, SearchUserAdapter.UserViewHolder> {

    public SearchUserAdapter(@NonNull FirebaseRecyclerOptions<Users> options) {
        super(options);
    }

    @Override
    protected void onBindViewHolder(@NonNull UserViewHolder holder, int position, @NonNull Users model) {
        String phone = model.getPhoneNumber() != null ? model.getPhoneNumber() : "";
        String displayPhone = phone.startsWith("0") ? phone.substring(1) : phone;
        holder.userNumber.setText("+84 " + displayPhone);

        if (model.getUid() != null && model.getUid().equals(Utils.getUserId())) {
            holder.userName.setText(model.getUserName() + " (You)");
        } else {
            holder.userName.setText(model.getUserName());
        }

        ImageLoader.load(holder.avatar, model.getAvatarUrl(), R.drawable.ic_person);

        holder.avatar.setOnClickListener(v -> {
            Context context = v.getContext();
            Intent intent = new Intent(context, UserProfileActivity.class);
            intent.putExtra("userId", model.getUid());
            context.startActivity(intent);
        });

        holder.itemView.setOnClickListener(v -> {
            Context context = v.getContext();
            Intent intent = new Intent(context, ChatActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.putExtra("userId", model.getUid());
            intent.putExtra("userName", model.getUserName());
            intent.putExtra("phoneNumber", model.getPhoneNumber());
            context.startActivity(intent);
        });
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.search_user_row, parent, false);
        return new UserViewHolder(view);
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
