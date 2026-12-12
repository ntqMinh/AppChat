package vn.edu.course.chat.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.firebase.database.FirebaseDatabase;

import vn.edu.course.chat.R;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.activities.MainActivity;
import vn.edu.course.chat.databinding.FragmentOTPBinding;
import vn.edu.course.chat.models.Users;
import vn.edu.course.chat.viewmodels.AuthViewModel;

public class OTPFragment extends Fragment {

    private FragmentOTPBinding binding;
    private AuthViewModel viewModel;
    private String number;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentOTPBinding.inflate(inflater, container, false);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        getUserNumber();
        observeViewModel();
        onLoginButtonClicked();
        onBackPressed();

        if (number == null) {
            Toast.makeText(requireContext(), "Missing phone number", Toast.LENGTH_SHORT).show();
            return;
        }
        if (savedInstanceState == null && viewModel.verificationId.getValue() == null) {
            Toast.makeText(requireContext(), "Sending OTP...", Toast.LENGTH_SHORT).show();
            sendOTP();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void getUserNumber() {
        if (getArguments() != null) {
            number = getArguments().getString("number");
            if (number != null) {
                // Bỏ số 0 đầu (khớp với AuthViewModel) rồi hiển thị kèm mã vùng Việt Nam
                String display = number.startsWith("0") ? number.substring(1) : number;
                binding.number.setText("+84 " + display);
            }
        }
    }

    private void onBackPressed() {
        binding.toolbar.setNavigationOnClickListener(v ->
                NavHostFragment.findNavController(this)
                        .navigate(R.id.action_OTPFragment_to_loginFragment));
    }

    private void onLoginButtonClicked() {
        binding.btnContinue.setOnClickListener(v -> {
            String otp = binding.etOtp.getText().toString();
            if (otp.length() != 6) {
                Toast.makeText(requireContext(), "Invalid OTP", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "Verifying OTP...", Toast.LENGTH_SHORT).show();
                verifyOTP(otp);
            }
        });
    }

    private void observeViewModel() {
        viewModel.otpSent.observe(getViewLifecycleOwner(), sent -> {
            if (Boolean.TRUE.equals(sent)) {
                Toast.makeText(requireContext(), "OTP Sent", Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.isSignedIn.observe(getViewLifecycleOwner(), signedIn -> {
            if (signedIn == null) return;

            if (signedIn) {
                Toast.makeText(requireContext(), getString(R.string.login_successful), Toast.LENGTH_SHORT).show();
                checkExistingUserAndNavigate();
            } else {
                String err = viewModel.errorMessage.getValue();
                String msg = (err != null && !err.isEmpty())
                        ? getString(R.string.login_failed) + ": " + err
                        : getString(R.string.login_failed);
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void checkExistingUserAndNavigate() {
        String uid = Utils.getUserId();
        if (uid.isEmpty()) {
            navigateToUserDetail();
            return;
        }
        FirebaseDatabase.getInstance()
                .getReference("AllUsers")
                .child("Users")
                .child(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!isAdded()) return;
                    Users existing = snapshot.getValue(Users.class);
                    if (existing != null && existing.getUserName() != null
                            && !existing.getUserName().trim().isEmpty()) {
                        startActivity(new Intent(requireContext(), MainActivity.class));
                        requireActivity().finishAffinity();
                    } else {
                        navigateToUserDetail();
                    }
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        navigateToUserDetail();
                    }
                });
    }

    private void navigateToUserDetail() {
        Bundle bundle = new Bundle();
        bundle.putString("number", number);
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_OTPFragment_to_userDetail, bundle);
    }

    private void verifyOTP(String otp) {
        viewModel.signInWithPhoneAuthCredential(otp, requireActivity());
    }

    private void sendOTP() {
        viewModel.sendOTP(number, requireActivity());
    }
}