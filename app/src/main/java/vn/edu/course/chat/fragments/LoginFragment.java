package vn.edu.course.chat.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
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
import vn.edu.course.chat.databinding.FragmentLoginBinding;
import vn.edu.course.chat.models.Users;
import vn.edu.course.chat.viewmodels.AuthViewModel;

public class LoginFragment extends Fragment {
    private FragmentLoginBinding binding;
    private AuthViewModel viewModel;
    private boolean isEmailMode = true;
    private boolean isSignUpMode = false;
    private String pendingEmail = "";

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupAuthModeToggle();
        setupEmailModeToggle();
        observeViewModel();
        updateUiState();

        binding.btnContinue.setOnClickListener(v -> {
            if (isEmailMode) {
                handleEmailAuth();
            } else {
                handlePhoneAuth();
            }
        });
    }

    private void setupAuthModeToggle() {
        binding.toggleAuthMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            isEmailMode = (checkedId == R.id.btn_tab_email);
            updateUiState();
        });
    }

    private void setupEmailModeToggle() {
        binding.tvToggleEmailMode.setOnClickListener(v -> {
            isSignUpMode = !isSignUpMode;
            updateUiState();
        });
    }

    private void updateUiState() {
        if (isEmailMode) {
            binding.layoutEmail.setVisibility(View.VISIBLE);
            binding.layoutPhone.setVisibility(View.GONE);
            binding.tilConfirmPassword.setVisibility(isSignUpMode ? View.VISIBLE : View.GONE);
            if (!isSignUpMode) {
                binding.etConfirmPassword.setText("");
                binding.etConfirmPassword.setError(null);
            }
            binding.tvToggleEmailMode.setVisibility(View.VISIBLE);
            binding.tvTitle.setText(isSignUpMode ? "Sign Up to use" : "Sign In to use");
            binding.btnContinue.setText(isSignUpMode ? "Sign Up" : "Sign In");
            binding.tvToggleEmailMode.setText(isSignUpMode
                    ? "Already have an account? Sign In"
                    : "Don't have an account? Sign Up");
        } else {
            binding.layoutEmail.setVisibility(View.GONE);
            binding.layoutPhone.setVisibility(View.VISIBLE);
            binding.tvToggleEmailMode.setVisibility(View.GONE);
            binding.tvTitle.setText("Sign Up to use");
            binding.btnContinue.setText("Continue");
        }
    }

    private void handlePhoneAuth() {
        String raw = binding.etNumber.getText() != null
                ? binding.etNumber.getText().toString() : "";
        String number = Utils.normalizePhoneNumber(raw);

        if (number.length() != 10) {
            Toast.makeText(requireContext(), "Enter a valid number", Toast.LENGTH_SHORT).show();
            return;
        }

        Bundle bundle = new Bundle();
        bundle.putString("number", number);
        NavHostFragment.findNavController(LoginFragment.this)
                .navigate(R.id.action_loginFragment_to_OTPFragment, bundle);
    }

    private void handleEmailAuth() {
        String email = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null
                ? binding.etPassword.getText().toString() : "";

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.setError("Enter a valid email");
            return;
        }
        if (password.length() < 6) {
            binding.etPassword.setError("Password must be at least 6 characters");
            return;
        }
        if (isSignUpMode) {
            String confirmPassword = binding.etConfirmPassword.getText() != null
                    ? binding.etConfirmPassword.getText().toString() : "";
            if (!confirmPassword.equals(password)) {
                binding.etConfirmPassword.setError("Passwords do not match");
                return;
            }
        }

        pendingEmail = email;
        binding.btnContinue.setEnabled(false);
        if (isSignUpMode) {
            viewModel.signUpWithEmail(email, password, requireActivity());
        } else {
            viewModel.signInWithEmail(email, password, requireActivity());
        }
    }

    private void observeViewModel() {
        viewModel.isSignedIn.observe(getViewLifecycleOwner(), signedIn -> {
            if (signedIn == null) return;
            binding.btnContinue.setEnabled(true);

            if (signedIn) {
                viewModel.resetSignInState();
                Toast.makeText(requireContext(), getString(R.string.login_successful), Toast.LENGTH_SHORT).show();
                checkExistingUserAndNavigate();
            } else {
                String err = viewModel.errorMessage.getValue();
                String msg = (err != null && !err.isEmpty())
                        ? getString(R.string.login_failed) + ": " + err
                        : getString(R.string.login_failed);
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
                viewModel.resetSignInState();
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
        bundle.putString("email", pendingEmail);
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_loginFragment_to_userDetail, bundle);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}