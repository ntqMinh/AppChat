package vn.edu.course.chat.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import vn.edu.course.chat.R;
import vn.edu.course.chat.models.Users;

public class GroupMemberAdapter extends RecyclerView.Adapter<GroupMemberAdapter.MemberViewHolder> {

    private final List<Users> users = new ArrayList<>();
    private final Set<String> selectedIds = new HashSet<>();

    public void submitList(List<Users> list) {
        users.clear();
        users.addAll(list);
        notifyDataSetChanged();
    }

    public ArrayList<String> getSelectedUserIds() {
        return new ArrayList<>(selectedIds);
    }

    public void setSelectedUserIds(List<String> ids) {
        selectedIds.clear();
        if (ids != null) {
            selectedIds.addAll(ids);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.select_user_row, parent, false);
        return new MemberViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position) {
        Users user = users.get(position);
        holder.userName.setText(user.getUserName() != null ? user.getUserName() : "User");
        holder.userNumber.setText("+84 " + (user.getPhoneNumber() != null ? user.getPhoneNumber() : ""));

        String uid = user.getUid();
        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setChecked(uid != null && selectedIds.contains(uid));

        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (uid == null) return;
            if (isChecked) {
                selectedIds.add(uid);
            } else {
                selectedIds.remove(uid);
            }
        });

        holder.itemView.setOnClickListener(v -> holder.checkBox.toggle());
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    public static class MemberViewHolder extends RecyclerView.ViewHolder {
        TextView userName;
        TextView userNumber;
        CheckBox checkBox;

        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);
            userName = itemView.findViewById(R.id.user_name);
            userNumber = itemView.findViewById(R.id.user_number);
            checkBox = itemView.findViewById(R.id.cb_select);
        }
    }
}
