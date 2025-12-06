package com.google.firebase.console.appshop;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.console.appshop.model.Comment;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

public class CommentManagementAdapter extends ArrayAdapter<Comment> {

    public CommentManagementAdapter(@NonNull Context context, @NonNull List<Comment> comments) {
        super(context, 0, comments);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_comment_admin, parent, false);
        }

        Comment comment = getItem(position);

        TextView tvProductName = convertView.findViewById(R.id.tv_comment_product_name_admin);
        RatingBar ratingBar = convertView.findViewById(R.id.comment_rating_bar_admin);
        TextView tvCommentText = convertView.findViewById(R.id.tv_comment_text_admin);
        TextView tvUserName = convertView.findViewById(R.id.tv_comment_user_admin);
        Button btnDelete = convertView.findViewById(R.id.btn_delete_comment_admin);

        if (comment != null) {
            // Fetch and set product name
            FirebaseDatabase.getInstance().getReference("Products").child(comment.getProductId()).child("name")
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            String productName = snapshot.getValue(String.class);
                            tvProductName.setText("Sản phẩm: " + (productName != null ? productName : "N/A"));
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            tvProductName.setText("Sản phẩm: Lỗi tải tên");
                        }
                    });

            ratingBar.setRating(comment.getRating());
            tvCommentText.setText(comment.getCommentText());
            tvUserName.setText("- " + comment.getUserDisplayName());

            btnDelete.setOnClickListener(v -> {
                FirebaseDatabase.getInstance().getReference("Comments")
                        .child(comment.getProductId())
                        .child(comment.getCommentId())
                        .removeValue()
                        .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Đã xóa bình luận", Toast.LENGTH_SHORT).show());
            });
        }

        return convertView;
    }
}
