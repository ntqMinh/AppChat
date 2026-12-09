package vn.edu.course.chat.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import vn.edu.course.chat.activities.MainActivity;
import vn.edu.course.chat.R;
import vn.edu.course.chat.databinding.FragmentSplashBinding;
import vn.edu.course.chat.viewmodels.AuthViewModel;

public class SplashFragment extends Fragment {

    private FragmentSplashBinding binding;
    private AuthViewModel viewModel;
    private Handler handler;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSplashBinding.inflate(inflater, container, false);

        viewModel = new ViewModelProvider(requireActivity()).get(AuthViewModel.class);

        handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(() -> {
            if (!isAdded()) return;

            viewModel.isCurrentUser.observe(getViewLifecycleOwner(), isLoggedIn -> {
                if (isLoggedIn != null && isLoggedIn) {
                    startActivity(new Intent(requireContext(), MainActivity.class));
                    requireActivity().finishAffinity();
                } else {
                    NavHostFragment.findNavController(SplashFragment.this)
                            .navigate(R.id.action_splashFragment_to_loginFragment);
                }
            });
        }, 2500);

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (handler != null) {
            handler.removeCallbacksAndMessages(null); // tránh crash khi fragment đã bị hủy
        }
        binding = null;
    }
}