package com.google.firebase.console.appshop;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import de.hdodenhof.circleimageview.CircleImageView;

public class ProfileActivity extends AppCompatActivity {

    private ImageView ivBack;
    private ImageButton ivSettings;
    private CircleImageView ivAvatar;
    private EditText etName, etEmail, etAddress, etPassword, etPhone;
    private TextView tvOrderHistory;

    private FirebaseAuth mAuth;
    private DatabaseReference userDbRef;
    private ValueEventListener userProfileListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.profile);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        userDbRef = FirebaseDatabase.getInstance().getReference("Users").child(currentUser.getUid());

        bindViews();
        setupListeners();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navigateToHome();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        attachUserProfileListener();
    }

    @Override
    protected void onStop() {
        super.onStop();
        detachUserProfileListener();
    }

    private void bindViews() {
        ivBack = findViewById(R.id.iv_back);
        ivSettings = findViewById(R.id.iv_settings);
        ivAvatar = findViewById(R.id.iv_profile_avatar);
        etName = findViewById(R.id.et_name);
        etEmail = findViewById(R.id.et_email);
        etAddress = findViewById(R.id.et_address);
        etPassword = findViewById(R.id.et_password);
        etPhone = findViewById(R.id.et_phone);
        tvOrderHistory = findViewById(R.id.tv_order_history);
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> navigateToHome());

        ivSettings.setOnClickListener(v -> {
            // Removed ContextThemeWrapper to resolve build error
            PopupMenu popup = new PopupMenu(ProfileActivity.this, v);
            popup.getMenuInflater().inflate(R.menu.profile_settings_menu, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                int itemId = item.getItemId();
                if (itemId == R.id.action_edit_profile) {
                    startActivity(new Intent(ProfileActivity.this, EditProfileActivity.class));
                    return true;
                } else if (itemId == R.id.action_logout) {
                    mAuth.signOut();
                    Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    return true;
                }
                return false;
            });
            popup.show();
        });

        tvOrderHistory.setOnClickListener(v -> {
            startActivity(new Intent(this, OrderHistoryActivity.class));
        });

    }

    private void attachUserProfileListener() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        // Set non-changing info once
        etEmail.setText(currentUser.getEmail());
        etPassword.setText("●●●●●●●●");

        userProfileListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                // Update name from Auth as it can change
                FirebaseUser updatedUser = mAuth.getCurrentUser();
                if (updatedUser != null) {
                    etName.setText(updatedUser.getDisplayName() != null && !updatedUser.getDisplayName().isEmpty() ? updatedUser.getDisplayName() : "User");
                    Uri photoUrl = updatedUser.getPhotoUrl();
                    if (photoUrl != null) {
                        Glide.with(ProfileActivity.this).load(photoUrl).placeholder(R.drawable.logo_splash).into(ivAvatar);
                    } else {
                        Glide.with(ProfileActivity.this).load(R.drawable.logo_splash).into(ivAvatar);
                    }
                }
                
                // Update info from Realtime Database
                if (snapshot.exists()) {
                    String address = snapshot.child("address").getValue(String.class);
                    etAddress.setText(address != null && !address.isEmpty() ? address : "No address set");

                    String phone = snapshot.child("phone").getValue(String.class);
                    etPhone.setText(phone != null && !phone.isEmpty() ? phone : "No phone set");

                    // Prefer name from Realtime Database if it exists
                     String dbName = snapshot.child("name").getValue(String.class);
                     if (dbName != null && !dbName.isEmpty()) {
                        etName.setText(dbName);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ProfileActivity.this, "Failed to load user details.", Toast.LENGTH_SHORT).show();
            }
        };
        userDbRef.addValueEventListener(userProfileListener);
    }

    private void detachUserProfileListener() {
        if (userDbRef != null && userProfileListener != null) {
            userDbRef.removeEventListener(userProfileListener);
        }
    }

    private void navigateToHome() {
        Intent intent = new Intent(ProfileActivity.this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
    }
}
