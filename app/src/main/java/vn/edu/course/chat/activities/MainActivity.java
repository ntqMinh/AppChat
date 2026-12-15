package vn.edu.course.chat.activities;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import vn.edu.course.chat.R;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.databinding.ActivityMainBinding;
import vn.edu.course.chat.fragments.ChatFragment;
import vn.edu.course.chat.fragments.ProfileFragment;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;

public class MainActivity extends AppCompatActivity {

    private static final String KEY_SELECTED_TAB = "selected_tab";
    private ActivityMainBinding binding;
    private int selectedTabId = R.id.chats;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        EdgeToEdge.enable(this);
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(binding.frameLayout.getId(), new ChatFragment())
                    .commit();
        } else {
            selectedTabId = savedInstanceState.getInt(KEY_SELECTED_TAB, R.id.chats);
            binding.bottomNavView.setSelectedItemId(selectedTabId);
        }

        binding.bottomNavView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            selectedTabId = id;
            if (id == R.id.chats) {
                getSupportFragmentManager().beginTransaction()
                        .replace(binding.frameLayout.getId(), new ChatFragment())
                        .commit();
                return true;
            } else if (id == R.id.profile) {
                getSupportFragmentManager().beginTransaction()
                        .replace(binding.frameLayout.getId(), new ProfileFragment())
                        .commit();
                return true;
            }
            return false;
        });

        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.search) {
                startActivity(new Intent(this, SearchUserActivity.class));
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        updatePresence(true);
    }

    @Override
    protected void onStop() {
        super.onStop();
        updatePresence(false);
    }

    private void updatePresence(boolean online) {
        String uid = Utils.getUserId();
        if (uid.isEmpty()) return;
        DatabaseReference userRef = FirebaseDatabase.getInstance()
                .getReference("AllUsers")
                .child("Users")
                .child(uid);
        userRef.child("online").setValue(online);
        userRef.child("lastSeen").setValue(System.currentTimeMillis());
        if (online) {
            userRef.child("online").onDisconnect().setValue(false);
            userRef.child("lastSeen").onDisconnect().setValue(ServerValue.TIMESTAMP);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_SELECTED_TAB, selectedTabId);
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        binding.toolbar.setTitle(R.string.app_name);
        binding.bottomNavView.getMenu().findItem(R.id.chats).setTitle(R.string.tab_chats);
        binding.bottomNavView.getMenu().findItem(R.id.profile).setTitle(R.string.tab_profile);
        Fragment current = selectedTabId == R.id.profile ? new ProfileFragment() : new ChatFragment();
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(binding.frameLayout.getId(), current)
                .commitAllowingStateLoss();
    }
}