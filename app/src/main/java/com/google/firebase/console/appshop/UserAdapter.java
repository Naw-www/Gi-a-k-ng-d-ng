package com.google.firebase.console.appshop;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.FirebaseDatabase;

import java.util.List;

public class UserAdapter extends ArrayAdapter<String> {

    private List<String> userEmails;

    public UserAdapter(@NonNull Context context, @NonNull List<String> userEmails) {
        super(context, 0, userEmails);
        this.userEmails = userEmails;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_user_admin, parent, false);
        }

        String userEmail = getItem(position);

        TextView tvUserEmail = convertView.findViewById(R.id.tv_user_email_admin);
        Button btnDeleteUser = convertView.findViewById(R.id.btn_delete_user_admin);

        tvUserEmail.setText(userEmail);

        btnDeleteUser.setOnClickListener(v -> {
            // For now, just a toast. Implement user deletion logic later.
            Toast.makeText(getContext(), "User deletion not implemented yet.", Toast.LENGTH_SHORT).show();
        });

        return convertView;
    }
}
