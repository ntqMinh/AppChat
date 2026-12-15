package vn.edu.course.chat.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.database.FirebaseDatabase;

import vn.edu.course.chat.Utils;
import vn.edu.course.chat.activities.MainActivity;
import vn.edu.course.chat.databinding.FragmentUserDetailBinding;
import vn.edu.course.chat.models.Users;

public class UserDetail extends Fragment {

    private FragmentUserDetailBinding binding;
    private String username = "";
    private String userNumber = "";
    private String userEmail = "";
    private String userId = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentUserDetailBinding.inflate(inflater, container, false);

        getDetails();

        return binding.getRoot();
    }

    private void getDetails() {
        // Lấy số điện thoại/email và userId trước khi người dùng bấm nút
        Bundle bundle = getArguments();
        if (bundle != null) {
            String num = bundle.getString("number");
            userNumber = num != null ? num : "";
            String email = bundle.getString("email");
            userEmail = email != null ? email : "";
        }
        if (userEmail.isEmpty() && Utils.getFirebaseAuthInstance().getCurrentUser() != null) {
            String authEmail = Utils.getFirebaseAuthInstance().getCurrentUser().getEmail();
            if (authEmail != null) {
                userEmail = authEmail;
            }
        }
        userId = Utils.getUserId();

        binding.btnContinue.setOnClickListener(v -> {
            username = binding.etUsername.getText().toString().trim();

            if (username.isEmpty()) {
                binding.etUsername.setError("User name cannot be empty");
            } else {
                Users user = new Users(userId, userNumber, username);
                user.setEmail(userEmail);

                FirebaseDatabase.getInstance()
                        .getReference("AllUsers")
                        .child("Users")
                        .child(userId)
                        .setValue(user);

                startActivity(new Intent(requireContext(), MainActivity.class));
                requireActivity().finishAffinity();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}