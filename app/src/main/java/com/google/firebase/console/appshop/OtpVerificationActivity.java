package com.google.firebase.console.appshop;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class OtpVerificationActivity extends AppCompatActivity {

    private EditText etOtp;
    private Button btnVerifyOtp;
    private String registrationId, email, password;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.otp_verification);

        etOtp = findViewById(R.id.et_otp);
        btnVerifyOtp = findViewById(R.id.btn_verify_otp);

        Intent intent = getIntent();
        registrationId = intent.getStringExtra("registrationId");
        email = intent.getStringExtra("email");
        password = intent.getStringExtra("password");

        if (registrationId == null) {
            Toast.makeText(this, "Error: Registration ID is missing.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        mDatabase = FirebaseDatabase.getInstance().getReference();

        btnVerifyOtp.setOnClickListener(v -> {
            String enteredOtp = etOtp.getText().toString().trim();
            if (enteredOtp.isEmpty() || enteredOtp.length() < 6) {
                Toast.makeText(this, "Please enter a valid 6-digit OTP.", Toast.LENGTH_SHORT).show();
                return;
            }
            verifyOtpFromDatabase(enteredOtp);
        });
    }

    private void verifyOtpFromDatabase(String enteredOtp) {
        DatabaseReference otpRef = mDatabase.child("pending_registrations").child(registrationId).child("otp");

        otpRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String correctOtp = snapshot.getValue(String.class);
                if (correctOtp != null && correctOtp.equals(enteredOtp)) {
                    createUser(email, password);
                } else {
                    Toast.makeText(OtpVerificationActivity.this, "Invalid OTP. Please try again.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(OtpVerificationActivity.this, "Failed to verify OTP: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void createUser(String email, String password) {
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(OtpVerificationActivity.this, "Registration successful.", Toast.LENGTH_SHORT).show();

                        // Clean up the pending registration node
                        mDatabase.child("pending_registrations").child(registrationId).removeValue();

                        Intent intent = new Intent(OtpVerificationActivity.this, MainActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        Toast.makeText(OtpVerificationActivity.this, "Authentication failed: " + task.getException().getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
