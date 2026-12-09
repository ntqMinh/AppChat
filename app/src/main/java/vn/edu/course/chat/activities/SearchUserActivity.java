package vn.edu.course.chat.activities;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.firebase.ui.database.FirebaseRecyclerOptions;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;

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

        if (savedInstanceState != null) {
            lastQuery = savedInstanceState.getString(KEY_LAST_QUERY, "");
            if (!lastQuery.isEmpty()) {
                binding.etSearch.setText(lastQuery);
                setupSearchRecyclerView(lastQuery);
            }
        }

        binding.searchBtn.setOnClickListener(v -> {
            String searchText = binding.etSearch.getText() != null
                    ? binding.etSearch.getText().toString().trim()
                    : "";

            if (searchText.isEmpty()) {
                binding.etSearch.setError("Please enter a name or phone number");
            } else {
                lastQuery = searchText;
                setupSearchRecyclerView(searchText);
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_LAST_QUERY, lastQuery);
    }

    private void setupSearchRecyclerView(String searchText) {
        if (adapter != null) {
            adapter.stopListening();
        }

        DatabaseReference usersRef = FirebaseDatabase.getInstance()
                .getReference("AllUsers")
                .child("Users");

        Query query;
        if (isPhoneQuery(searchText)) {
            String normalizedPhone = Utils.normalizePhoneNumber(searchText);
            query = usersRef.orderByChild("phoneNumber")
                    .startAt(normalizedPhone)
                    .endAt(normalizedPhone + "\uf8ff");
        } else {
            query = usersRef.orderByChild("userName")
                    .startAt(searchText)
                    .endAt(searchText + "\uf8ff");
        }

        FirebaseRecyclerOptions<Users> options = new FirebaseRecyclerOptions.Builder<Users>()
                .setQuery(query, Users.class)
                .build();

        adapter = new SearchUserAdapter(options);
        binding.userList.setLayoutManager(new LinearLayoutManager(this));
        binding.userList.setAdapter(adapter);
        adapter.startListening();
    }

    private boolean isPhoneQuery(String input) {
        return input.matches("^[+\\d\\s.-]+$");
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (adapter != null) {
            adapter.startListening();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (adapter != null) {
            adapter.stopListening();
        }
    }
}
