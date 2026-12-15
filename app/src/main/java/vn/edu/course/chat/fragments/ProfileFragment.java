package vn.edu.course.chat.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.fragment.app.Fragment;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import vn.edu.course.chat.ImageLoader;
import vn.edu.course.chat.R;
import vn.edu.course.chat.SupabaseStorageHelper;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.activities.AuthActivity;
import vn.edu.course.chat.activities.FriendsActivity;
import vn.edu.course.chat.databinding.FragmentProfileBinding;
import vn.edu.course.chat.models.Users;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private DatabaseReference userRef;
    private ActivityResultLauncher<String> avatarPickerLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        avatarPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        uploadAvatar(uri);
                    }
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);

        String uid = Utils.getUserId();
        if (!uid.isEmpty()) {
            userRef = FirebaseDatabase.getInstance()
                    .getReference("AllUsers")
                    .child("Users")
                    .child(uid);
            loadUserProfile();
        }

        binding.btnChangeAvatar.setOnClickListener(v -> avatarPickerLauncher.launch("image/*"));
        binding.cardAvatar.setOnClickListener(v -> avatarPickerLauncher.launch("image/*"));
        binding.btnUpdateProfile.setOnClickListener(v -> updateProfile());
        binding.btnFriends.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), FriendsActivity.class)));
        binding.btnLogout.setOnClickListener(v -> logout());
        binding.btnLangEn.setOnClickListener(v -> setLanguage("en"));
        binding.btnLangVi.setOnClickListener(v -> setLanguage("vi"));

        return binding.getRoot();
    }

    private void loadUserProfile() {
        userRef.get().addOnSuccessListener(snapshot -> {
            if (binding == null) return;
            Users user = snapshot.getValue(Users.class);
            if (user != null) {
                binding.etUsername.setText(user.getUserName());
                String phone = user.getPhoneNumber();
                String email = user.getEmail();
                if ((email == null || email.isEmpty())
                        && Utils.getFirebaseAuthInstance().getCurrentUser() != null) {
                    email = Utils.getFirebaseAuthInstance().getCurrentUser().getEmail();
                }
                binding.tvPhoneNumber.setText(Utils.formatContactInfo(phone, email));
                ImageLoader.load(binding.ivAvatar, user.getAvatarUrl(), R.drawable.ic_person);
            }
        });
    }

    private void uploadAvatar(Uri imageUri) {
        String uid = Utils.getUserId();
        if (uid.isEmpty() || userRef == null) return;

        Toast.makeText(requireContext(), getString(R.string.uploading), Toast.LENGTH_SHORT).show();
        binding.btnChangeAvatar.setEnabled(false);

        String path = "avatars/" + uid + "_" + System.currentTimeMillis() + ".jpg";
        SupabaseStorageHelper.uploadFile(requireContext(), imageUri, path, new SupabaseStorageHelper.UploadCallback() {
            @Override
            public void onSuccess(String publicUrl) {
                userRef.child("avatarUrl").setValue(publicUrl)
                        .addOnSuccessListener(unused -> {
                            if (binding != null && isAdded()) {
                                binding.btnChangeAvatar.setEnabled(true);
                                ImageLoader.load(binding.ivAvatar, publicUrl, R.drawable.ic_person);
                                Toast.makeText(requireContext(), getString(R.string.avatar_updated), Toast.LENGTH_SHORT).show();
                            }
                        });
            }

            @Override
            public void onError(String errorMessage) {
                if (binding != null && isAdded()) {
                    binding.btnChangeAvatar.setEnabled(true);
                    String msg = "FILE_TOO_LARGE".equals(errorMessage)
                            ? getString(R.string.file_too_large)
                            : getString(R.string.upload_failed, errorMessage);
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void updateProfile() {
        if (userRef == null) return;
        String newName = binding.etUsername.getText() != null
                ? binding.etUsername.getText().toString().trim()
                : "";
        if (newName.isEmpty()) {
            binding.etUsername.setError(getString(R.string.username_empty_error));
            return;
        }

        binding.btnUpdateProfile.setEnabled(false);
        userRef.child("userName").setValue(newName)
                .addOnSuccessListener(unused -> {
                    if (binding != null && isAdded()) {
                        binding.btnUpdateProfile.setEnabled(true);
                        Toast.makeText(requireContext(), getString(R.string.profile_updated), Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    if (binding != null && isAdded()) {
                        binding.btnUpdateProfile.setEnabled(true);
                        Toast.makeText(requireContext(), getString(R.string.update_failed, e.getMessage()), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setLanguage(String langTag) {
        LocaleListCompat current = AppCompatDelegate.getApplicationLocales();
        String currentTag = current.isEmpty()
                ? getResources().getConfiguration().getLocales().get(0).getLanguage()
                : current.toLanguageTags();
        if (currentTag.startsWith(langTag)) {
            return;
        }
        LocaleListCompat locales = LocaleListCompat.forLanguageTags(langTag);
        AppCompatDelegate.setApplicationLocales(locales);
    }

    private void logout() {
        Utils.getFirebaseAuthInstance().signOut();
        Intent intent = new Intent(requireContext(), AuthActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finishAffinity();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
