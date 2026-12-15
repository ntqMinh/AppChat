package vn.edu.course.chat.viewmodels;

import android.app.Activity;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.FirebaseException;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;

import java.util.concurrent.TimeUnit;

import vn.edu.course.chat.Utils;

public class AuthViewModel extends ViewModel {

    private final MutableLiveData<String> _verificationId = new MutableLiveData<>();
    public final LiveData<String> verificationId = _verificationId;

    // Trạng thái gửi OTP: null = chưa gửi, true = đã gửi, false = gửi thất bại
    private final MutableLiveData<Boolean> _otpSent = new MutableLiveData<>();
    public final LiveData<Boolean> otpSent = _otpSent;

    // Trạng thái đăng nhập: null = chưa có kết quả
    private final MutableLiveData<Boolean> _isSignedIn = new MutableLiveData<>();
    public final LiveData<Boolean> isSignedIn = _isSignedIn;

    private final MutableLiveData<String> _errorMessage = new MutableLiveData<>();
    public final LiveData<String> errorMessage = _errorMessage;

    // Người dùng đã đăng nhập sẵn từ trước chưa (dùng ở SplashFragment để điều hướng)
    private final MutableLiveData<Boolean> _isCurrentUser = new MutableLiveData<>(false);
    public final LiveData<Boolean> isCurrentUser = _isCurrentUser;

    public AuthViewModel() {
        if (Utils.getFirebaseAuthInstance().getCurrentUser() != null) {
            _isCurrentUser.setValue(true);
        }
    }

    public void sendOTP(String phoneNumber, Activity activity) {
        String phone = phoneNumber.startsWith("0") ? phoneNumber.substring(1) : phoneNumber;

        PhoneAuthProvider.OnVerificationStateChangedCallbacks callbacks =
                new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                    @Override
                    public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                        // Firebase tự xác minh được (không cần nhập mã) -> đăng nhập luôn
                        signInWithCredential(credential, activity);
                    }

                    @Override
                    public void onVerificationFailed(@NonNull FirebaseException e) {
                        Log.e("AuthViewModel", "Verification failed: " + e.getMessage(), e);
                        Toast.makeText(activity, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        _otpSent.setValue(false);
                    }

                    @Override
                    public void onCodeSent(@NonNull String id,
                                           @NonNull PhoneAuthProvider.ForceResendingToken token) {
                        _verificationId.setValue(id);
                        _otpSent.setValue(true);
                    }
                };

        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(Utils.getFirebaseAuthInstance())
                .setPhoneNumber("+84" + phone)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)
                .build();

        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    public void signInWithPhoneAuthCredential(String otp, Activity activity) {
        String id = _verificationId.getValue();
        if (id == null) {
            _errorMessage.setValue("OTP has not been received yet. Please wait for 'OTP Sent' or check your connection.");
            _isSignedIn.setValue(false);
            return;
        }

        PhoneAuthCredential credential = PhoneAuthProvider.getCredential(id, otp);
        signInWithCredential(credential, activity);
    }

    public void signInWithEmail(String email, String password, Activity activity) {
        _errorMessage.setValue(null);
        Utils.getFirebaseAuthInstance()
                .signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(activity, task -> {
                    if (!task.isSuccessful() && task.getException() != null) {
                        Log.e("AuthViewModel", "Email sign in failed", task.getException());
                        _errorMessage.setValue(task.getException().getMessage());
                    }
                    _isSignedIn.setValue(task.isSuccessful());
                });
    }

    public void signUpWithEmail(String email, String password, Activity activity) {
        _errorMessage.setValue(null);
        Utils.getFirebaseAuthInstance()
                .createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(activity, task -> {
                    if (!task.isSuccessful() && task.getException() != null) {
                        Log.e("AuthViewModel", "Email sign up failed", task.getException());
                        _errorMessage.setValue(task.getException().getMessage());
                    }
                    _isSignedIn.setValue(task.isSuccessful());
                });
    }

    public void resetSignInState() {
        _isSignedIn.setValue(null);
        _errorMessage.setValue(null);
    }

    private void signInWithCredential(PhoneAuthCredential credential, Activity activity) {
        Utils.getFirebaseAuthInstance()
                .signInWithCredential(credential)
                .addOnCompleteListener(activity, task -> {
                    if (!task.isSuccessful() && task.getException() != null) {
                        Log.e("AuthViewModel", "Sign in failed", task.getException());
                        _errorMessage.setValue(task.getException().getMessage());
                    }
                    _isSignedIn.setValue(task.isSuccessful());
                });
    }
}