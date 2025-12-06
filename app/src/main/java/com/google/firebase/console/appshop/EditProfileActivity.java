package com.google.firebase.console.appshop;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.ArrayList;
import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

public class EditProfileActivity extends AppCompatActivity {

    private ImageView ivBack, ivSave;
    private CircleImageView ivAvatar;
    private FloatingActionButton fabChangeAvatar;
    private EditText etName, etEmail, etAddress, etPhone;
    private Button btnChangePassword, btnSaveChanges;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private DatabaseReference userDbRef;
    private StorageReference storageRef;

    private Uri imageUri;

    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    imageUri = result.getData().getData();
                    Glide.with(this).load(imageUri).into(ivAvatar);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.edit_profile);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }
        userDbRef = FirebaseDatabase.getInstance().getReference("Users").child(currentUser.getUid());
        storageRef = FirebaseStorage.getInstance().getReference("avatars");

        bindViews();
        setupListeners();
        loadUserProfile();
    }

    private void bindViews() {
        ivBack = findViewById(R.id.iv_back_edit);
        ivSave = findViewById(R.id.iv_save_profile);
        ivAvatar = findViewById(R.id.iv_avatar_edit);
        fabChangeAvatar = findViewById(R.id.fab_change_avatar);
        etName = findViewById(R.id.et_name_edit);
        etEmail = findViewById(R.id.et_email_edit);
        etAddress = findViewById(R.id.et_address_edit);
        etPhone = findViewById(R.id.et_phone_edit);
        btnChangePassword = findViewById(R.id.btn_change_password);
        btnSaveChanges = findViewById(R.id.btn_save_changes);
        progressBar = findViewById(R.id.progressBar_edit);
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());
        ivSave.setOnClickListener(v -> saveAllChanges());
        btnSaveChanges.setOnClickListener(v -> saveAllChanges());
        fabChangeAvatar.setOnClickListener(v -> openFileChooser());

        btnChangePassword.setOnClickListener(v -> {
            String email = etEmail.getText().toString();
            if (!TextUtils.isEmpty(email)) {
                mAuth.sendPasswordResetEmail(email)
                        .addOnSuccessListener(aVoid -> Toast.makeText(this, "Password reset email sent.", Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e -> Toast.makeText(this, "Failed to send reset email.", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void loadUserProfile() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        etEmail.setText(currentUser.getEmail());
        etName.setText(currentUser.getDisplayName());

        if (currentUser.getPhotoUrl() != null) {
            Glide.with(this).load(currentUser.getPhotoUrl()).placeholder(R.drawable.logo_splash).into(ivAvatar);
        } else {
            Glide.with(this).load(R.drawable.logo_splash).into(ivAvatar);
        }

        userDbRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String address = snapshot.child("address").getValue(String.class);
                    etAddress.setText(address);
                    String phone = snapshot.child("phone").getValue(String.class);
                    etPhone.setText(phone);
                    if (snapshot.child("name").exists()){
                         etName.setText(snapshot.child("name").getValue(String.class));
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(EditProfileActivity.this, "Failed to load details.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openFileChooser() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        pickImageLauncher.launch(intent);
    }

    private void saveAllChanges() {
        setLoading(true);
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            setLoading(false);
            return;
        }

        String newName = etName.getText().toString().trim();
        String newAddress = etAddress.getText().toString().trim();
        String newPhone = etPhone.getText().toString().trim();

        // Task for image upload (if any)
        Task<Uri> imageUploadTask = null;
        if (imageUri != null) {
            final StorageReference fileRef = storageRef.child(user.getUid() + ".jpg");
            imageUploadTask = fileRef.putFile(imageUri)
                    .continueWithTask(task -> {
                        if (!task.isSuccessful()) {
                            throw task.getException();
                        }
                        return fileRef.getDownloadUrl();
                    });
        }

        // After image is uploaded (or if no new image), update profile
        Task<Void> finalUpdateTask;
        if (imageUploadTask != null) {
            finalUpdateTask = imageUploadTask.onSuccessTask(uri -> updateProfile(user, newName, newAddress, newPhone, uri));
        } else {
            finalUpdateTask = updateProfile(user, newName, newAddress, newPhone, null);
        }

        finalUpdateTask.addOnCompleteListener(task -> {
            setLoading(false);
            if (task.isSuccessful()) {
                Toast.makeText(EditProfileActivity.this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(EditProfileActivity.this, "Profile update failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private Task<Void> updateProfile(FirebaseUser user, String newName, String newAddress, String newPhone, Uri newImageUri) {
        UserProfileChangeRequest.Builder profileUpdatesBuilder = new UserProfileChangeRequest.Builder().setDisplayName(newName);
        if (newImageUri != null) {
            profileUpdatesBuilder.setPhotoUri(newImageUri);
        }

        Task<Void> authUpdateTask = user.updateProfile(profileUpdatesBuilder.build());
        
        Task<Void> dbNameTask = userDbRef.child("name").setValue(newName);
        Task<Void> dbAddressTask = userDbRef.child("address").setValue(newAddress);
        Task<Void> dbPhoneTask = userDbRef.child("phone").setValue(newPhone);

        return Tasks.whenAll(authUpdateTask, dbNameTask, dbAddressTask, dbPhoneTask);
    }

    private void setLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnSaveChanges.setEnabled(!isLoading);
        ivSave.setEnabled(!isLoading);
    }
}
