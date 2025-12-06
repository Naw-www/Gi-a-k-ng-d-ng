package com.google.firebase.console.appshop;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.console.appshop.model.Comment;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CommentManagementActivity extends AppCompatActivity {

    private ListView lvComments;
    private CommentManagementAdapter adapter;
    private List<Comment> commentList;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.comment_management);

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar_comment_management);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Quản lý bình luận");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        lvComments = findViewById(R.id.lv_comments_admin);
        commentList = new ArrayList<>();
        adapter = new CommentManagementAdapter(this, commentList);
        lvComments.setAdapter(adapter);

        mDatabase = FirebaseDatabase.getInstance().getReference("Comments");

        loadAllComments();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadAllComments() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                commentList.clear();
                for (DataSnapshot productSnapshot : dataSnapshot.getChildren()) {
                    for (DataSnapshot commentSnapshot : productSnapshot.getChildren()) {
                        Comment comment = commentSnapshot.getValue(Comment.class);
                        if (comment != null) {
                            commentList.add(comment);
                        }
                    }
                }
                Collections.sort(commentList, (o1, o2) -> Long.compare(o2.getTimestamp(), o1.getTimestamp()));
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(CommentManagementActivity.this, "Failed to load comments.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
