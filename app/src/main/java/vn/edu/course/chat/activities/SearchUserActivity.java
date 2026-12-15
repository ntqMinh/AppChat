package vn.edu.course.chat.activities;

import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import vn.edu.course.chat.R;
import vn.edu.course.chat.Utils;
import vn.edu.course.chat.adapters.SearchUserAdapter;
import vn.edu.course.chat.databinding.ActivitySearchUserBinding;
import vn.edu.course.chat.models.Users;

public class SearchUserActivity extends AppCompatActivity {

    private static final String KEY_LAST_QUERY = "last_query";
    private ActivitySearchUserBinding binding;
    private SearchUserAdapter adapter;
    private String lastQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySearchUserBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.search) {
                triggerSearch();
                return true;
            }
            return false;
        });

        adapter = new SearchUserAdapter();
        binding.userList.setLayoutManager(new LinearLayoutManager(this));
        binding.userList.setAdapter(adapter);

        if (savedInstanceState != null) {
            lastQuery = savedInstanceState.getString(KEY_LAST_QUERY, "");
            if (!lastQuery.isEmpty()) {
                binding.etSearch.setText(lastQuery);
                performSearch(lastQuery);
            }
        }

        binding.searchBtn.setOnClickListener(v -> triggerSearch());
    }

    private void triggerSearch() {
        String searchText = binding.etSearch.getText() != null
                ? binding.etSearch.getText().toString().trim()
                : "";

        if (searchText.isEmpty()) {
            binding.etSearch.setError(getString(R.string.search_hint));
        } else {
            lastQuery = searchText;
            performSearch(searchText);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_LAST_QUERY, lastQuery);
    }

    private void performSearch(String searchText) {
        String myUid = Utils.getUserId();
        if (myUid.isEmpty()) return;

        boolean phoneSearch = isPhoneQuery(searchText);
        boolean emailSearch = isEmailQuery(searchText);

        FirebaseDatabase.getInstance()
                .getReference("Friends")
                .child(myUid)
                .get()
                .addOnSuccessListener(friendSnap -> {
                    Set<String> friendIds = new HashSet<>();
                    for (DataSnapshot c : friendSnap.getChildren()) {
                        if (Boolean.TRUE.equals(c.getValue(Boolean.class))) {
                            friendIds.add(c.getKey());
                        }
                    }
                    queryUsers(searchText, phoneSearch, emailSearch, friendIds);
                })
                .addOnFailureListener(e -> queryUsers(searchText, phoneSearch, emailSearch, new HashSet<>()));
    }

    private void queryUsers(String searchText, boolean phoneSearch, boolean emailSearch, Set<String> friendIds) {
        String normalizedQuery = Utils.normalizePhoneNumber(searchText);
        String lowerQuery = searchText.toLowerCase(Locale.getDefault());

        FirebaseDatabase.getInstance()
                .getReference("AllUsers")
                .child("Users")
                .get()
                .addOnSuccessListener(usersSnap -> {
                    List<Users> results = new ArrayList<>();
                    for (DataSnapshot child : usersSnap.getChildren()) {
                        Users u = child.getValue(Users.class);
                        if (u == null || u.getUid() == null) continue;

                        if (phoneSearch) {
                            String normalizedUserPhone = Utils.normalizePhoneNumber(u.getPhoneNumber());
                            if (!normalizedQuery.isEmpty() && normalizedUserPhone.contains(normalizedQuery)) {
                                results.add(u);
                            }
                        } else if (emailSearch) {
                            String userEmail = u.getEmail() != null
                                    ? u.getEmail().toLowerCase(Locale.getDefault())
                                    : "";
                            if (!lowerQuery.isEmpty() && userEmail.contains(lowerQuery)) {
                                results.add(u);
                            }
                        } else if (friendIds.contains(u.getUid())) {
                            String name = u.getUserName() != null
                                    ? u.getUserName().toLowerCase(Locale.getDefault())
                                    : "";
                            if (name.contains(lowerQuery)) {
                                results.add(u);
                            }
                        }
                    }
                    adapter.submitList(results, friendIds);
                    if (results.isEmpty()) {
                        Toast.makeText(
                                this,
                                (phoneSearch || emailSearch)
                                        ? getString(R.string.no_user_found)
                                        : getString(R.string.search_name_friends_only),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
    }

    public static boolean isPhoneQuery(String input) {
        return input != null && input.matches("^[+\\d\\s.-]+$");
    }

    public static boolean isEmailQuery(String input) {
        return input != null && input.contains("@");
    }
}
