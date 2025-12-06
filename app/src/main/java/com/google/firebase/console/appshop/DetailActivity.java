package com.google.firebase.console.appshop;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.console.appshop.model.CartItem;
import com.google.firebase.console.appshop.model.Comment;
import com.google.firebase.console.appshop.model.Product;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DetailActivity extends AppCompatActivity {

    // ... (rest of the variables) ...
    private ImageView ivProductImage;
    private TextView tvProductName, tvProductPrice, tvProductDescription, tvQuantity;
    private Button btnAddToCart;
    private ImageButton btnIncreaseQuantity, btnDecreaseQuantity;
    private RatingBar ratingBar;
    private EditText etComment;
    private Button btnSubmitComment;
    private ListView lvComments;
    private CommentAdapter commentAdapter;
    private List<Comment> commentList;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;
    private String productId;
    private Product currentProduct;
    private int quantity = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.detail);

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar_detail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Chi tiết sản phẩm");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        productId = getIntent().getStringExtra("productId");
        mDatabase = FirebaseDatabase.getInstance().getReference();
        mAuth = FirebaseAuth.getInstance();

        bindViews();
        setupQuantityControls();
        loadProductDetails();
        setupCommentSection();
        loadComments();
    }

    // ... (rest of the methods) ...

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void bindViews() {
        ivProductImage = findViewById(R.id.iv_product_image_detail);
        tvProductName = findViewById(R.id.tv_product_name_detail);
        tvProductPrice = findViewById(R.id.tv_product_price_detail);
        tvProductDescription = findViewById(R.id.tv_product_description_detail);
        btnAddToCart = findViewById(R.id.btn_add_to_cart);
        tvQuantity = findViewById(R.id.tv_quantity);
        btnIncreaseQuantity = findViewById(R.id.btn_increase_quantity);
        btnDecreaseQuantity = findViewById(R.id.btn_decrease_quantity);
        ratingBar = findViewById(R.id.rating_bar);
        etComment = findViewById(R.id.et_comment);
        btnSubmitComment = findViewById(R.id.btn_submit_comment);
        lvComments = findViewById(R.id.lv_comments);
    }

    private void setupQuantityControls() {
        btnIncreaseQuantity.setOnClickListener(v -> {
            quantity++;
            tvQuantity.setText(String.valueOf(quantity));
        });
        btnDecreaseQuantity.setOnClickListener(v -> {
            if (quantity > 1) {
                quantity--;
                tvQuantity.setText(String.valueOf(quantity));
            }
        });
        btnAddToCart.setOnClickListener(v -> addToCart());
    }

    private void setupCommentSection() {
        commentList = new ArrayList<>();
        commentAdapter = new CommentAdapter(this, commentList);
        lvComments.setAdapter(commentAdapter);
        btnSubmitComment.setOnClickListener(v -> submitRatingAndComment());
    }

    private void loadProductDetails() {
        mDatabase.child("Products").child(productId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                currentProduct = dataSnapshot.getValue(Product.class);
                if (currentProduct != null) {
                    currentProduct.setId(dataSnapshot.getKey());
                    tvProductName.setText(currentProduct.getName());
                    NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
                    tvProductPrice.setText(formatter.format(currentProduct.getPrice()));
                    tvProductDescription.setText(currentProduct.getDescription());
                    Glide.with(DetailActivity.this).load(currentProduct.getImageUrl()).placeholder(R.mipmap.ic_launcher).error(android.R.drawable.ic_dialog_alert).into(ivProductImage);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError e) { /* Handle error */ }
        });
    }

    private void addToCart() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Vui lòng đăng nhập để thêm vào giỏ hàng", Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentProduct == null) {
            Toast.makeText(this, "Chưa tải được chi tiết sản phẩm.", Toast.LENGTH_SHORT).show();
            return;
        }
        DatabaseReference cartRef = mDatabase.child("Carts").child(currentUser.getUid());
        cartRef.orderByChild("productId").equalTo(productId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                        CartItem existingItem = snapshot.getValue(CartItem.class);
                        int newQuantity = existingItem.getQuantity() + quantity;
                        snapshot.getRef().child("quantity").setValue(newQuantity);
                        Toast.makeText(DetailActivity.this, "Đã cập nhật giỏ hàng", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    String cartItemId = cartRef.push().getKey();
                    CartItem newItem = new CartItem(cartItemId, productId, currentProduct.getName(), currentProduct.getPrice(), quantity, currentProduct.getImageUrl());
                    cartRef.child(cartItemId).setValue(newItem);
                    Toast.makeText(DetailActivity.this, "Đã thêm vào giỏ hàng", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(DetailActivity.this, "Không thể truy cập giỏ hàng.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void submitRatingAndComment() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Vui lòng đăng nhập để đánh giá", Toast.LENGTH_SHORT).show();
            return;
        }
        float rating = ratingBar.getRating();
        String commentText = etComment.getText().toString().trim();
        if (rating == 0) {
            Toast.makeText(this, "Vui lòng cho điểm sản phẩm", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();
        DatabaseReference commentRef = mDatabase.child("Comments").child(productId).child(userId);

        String displayName = currentUser.getDisplayName() != null ? currentUser.getDisplayName() : "Anonymous";
        String avatarUrl = currentUser.getPhotoUrl() != null ? currentUser.getPhotoUrl().toString() : null;

        Comment comment = new Comment(userId, productId, userId, displayName, avatarUrl, rating, commentText, System.currentTimeMillis());

        commentRef.setValue(comment).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "Gửi đánh giá thành công!", Toast.LENGTH_SHORT).show();
                etComment.setText("");
                ratingBar.setRating(0);
                updateProductRating();
            } else {
                Toast.makeText(this, "Gửi đánh giá thất bại.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateProductRating() {
        DatabaseReference commentsRef = mDatabase.child("Comments").child(productId);
        commentsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                double totalRating = 0;
                long ratingCount = 0;
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Comment comment = snapshot.getValue(Comment.class);
                    if (comment != null) {
                        totalRating += comment.getRating();
                        ratingCount++;
                    }
                }
                double newAverageRating = (ratingCount > 0) ? totalRating / ratingCount : 0;
                mDatabase.child("Products").child(productId).child("rating").setValue(newAverageRating);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                // Log or handle error
            }
        });
    }

    private void loadComments() {
        DatabaseReference commentsRef = mDatabase.child("Comments").child(productId);
        commentsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                commentList.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Comment comment = snapshot.getValue(Comment.class);
                    if (comment != null) {
                        commentList.add(comment);
                    }
                }
                commentAdapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(DetailActivity.this, "Failed to load comments.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
