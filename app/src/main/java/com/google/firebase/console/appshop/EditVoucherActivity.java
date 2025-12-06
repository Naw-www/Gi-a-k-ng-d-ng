package com.google.firebase.console.appshop;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.console.appshop.model.Product;
import com.google.firebase.console.appshop.model.Voucher;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class EditVoucherActivity extends AppCompatActivity {

    private EditText etVoucherTitle, etDiscountPercentage;
    private RecyclerView rvProductSelection;
    private Button btnSaveChanges;
    private ProductSelectionAdapter adapter;
    private List<Product> productList;
    private DatabaseReference productsRef, voucherRef;
    private String voucherId;
    private Voucher currentVoucher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_voucher);

        Toolbar toolbar = findViewById(R.id.toolbar_edit_voucher);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        voucherId = getIntent().getStringExtra("voucherId");
        if (voucherId == null) {
            Toast.makeText(this, "Voucher không hợp lệ.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        etVoucherTitle = findViewById(R.id.et_voucher_title_edit);
        etDiscountPercentage = findViewById(R.id.et_discount_percentage_edit);
        rvProductSelection = findViewById(R.id.rv_product_selection_edit);
        btnSaveChanges = findViewById(R.id.btn_save_voucher_changes);

        rvProductSelection.setLayoutManager(new LinearLayoutManager(this));
        productList = new ArrayList<>();
        adapter = new ProductSelectionAdapter(this, productList);
        rvProductSelection.setAdapter(adapter);

        productsRef = FirebaseDatabase.getInstance().getReference("Products");
        voucherRef = FirebaseDatabase.getInstance().getReference("Vouchers").child(voucherId);

        loadVoucherAndProducts();

        btnSaveChanges.setOnClickListener(v -> saveChanges());
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadVoucherAndProducts() {
        voucherRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                currentVoucher = snapshot.getValue(Voucher.class);
                if (currentVoucher != null) {
                    etVoucherTitle.setText(currentVoucher.getTitle());
                    etDiscountPercentage.setText(String.valueOf(currentVoucher.getDiscountPercentage()));
                    loadProducts();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(EditVoucherActivity.this, "Failed to load voucher.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadProducts() {
        productsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                productList.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Product product = snapshot.getValue(Product.class);
                    if (product != null) {
                        product.setId(snapshot.getKey());
                        productList.add(product);
                        if (currentVoucher.getProductIds().contains(product.getId())) {
                            adapter.getSelectedProducts().add(product);
                        }
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(EditVoucherActivity.this, "Failed to load products.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveChanges() {
        String title = etVoucherTitle.getText().toString().trim();
        String percentageStr = etDiscountPercentage.getText().toString().trim();
        List<Product> selectedProducts = adapter.getSelectedProducts();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(percentageStr) || selectedProducts.isEmpty()) {
            Toast.makeText(this, "Vui lòng điền đầy đủ thông tin và chọn ít nhất một sản phẩm.", Toast.LENGTH_SHORT).show();
            return;
        }

        int percentage;
        try {
            percentage = Integer.parseInt(percentageStr);
            if (percentage <= 0 || percentage > 100) {
                Toast.makeText(this, "Phần trăm giảm giá phải từ 1 đến 100.", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Phần trăm giảm giá không hợp lệ.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> newProductIds = selectedProducts.stream().map(Product::getId).collect(Collectors.toList());
        List<String> oldProductIds = currentVoucher.getProductIds();

        List<Task<Void>> tasks = new ArrayList<>();

        // Remove discount from old products that are no longer selected
        for (String productId : oldProductIds) {
            if (!newProductIds.contains(productId)) {
                Map<String, Object> productUpdate = new HashMap<>();
                productUpdate.put("discountPercentage", 0);
                tasks.add(productsRef.child(productId).updateChildren(productUpdate));
            }
        }

        // Add/update discount for new products
        for (String productId : newProductIds) {
            Map<String, Object> productUpdate = new HashMap<>();
            productUpdate.put("discountPercentage", percentage);
            tasks.add(productsRef.child(productId).updateChildren(productUpdate));
        }

        currentVoucher.setTitle(title);
        currentVoucher.setDiscountPercentage(percentage);
        currentVoucher.setProductIds(newProductIds);
        tasks.add(voucherRef.setValue(currentVoucher));

        Tasks.whenAll(tasks).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(EditVoucherActivity.this, "Cập nhật voucher thành công!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(EditVoucherActivity.this, "Đã có lỗi xảy ra.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
