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

public class VoucherManagementActivity extends AppCompatActivity {

    private EditText etVoucherTitle, etDiscountPercentage;
    private RecyclerView rvProductSelection;
    private Button btnCreateVoucher;
    private ProductSelectionAdapter adapter;
    private List<Product> productList;
    private DatabaseReference productsRef, vouchersRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voucher_management);

        Toolbar toolbar = findViewById(R.id.toolbar_voucher_management);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        etVoucherTitle = findViewById(R.id.et_voucher_title);
        etDiscountPercentage = findViewById(R.id.et_discount_percentage);
        rvProductSelection = findViewById(R.id.rv_product_selection);
        btnCreateVoucher = findViewById(R.id.btn_create_voucher);

        rvProductSelection.setLayoutManager(new LinearLayoutManager(this));
        productList = new ArrayList<>();
        adapter = new ProductSelectionAdapter(this, productList);
        rvProductSelection.setAdapter(adapter);

        productsRef = FirebaseDatabase.getInstance().getReference("Products");
        vouchersRef = FirebaseDatabase.getInstance().getReference("Vouchers");

        loadProducts();

        btnCreateVoucher.setOnClickListener(v -> createVoucher());
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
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
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(VoucherManagementActivity.this, "Failed to load products.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void createVoucher() {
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

        String voucherId = vouchersRef.push().getKey();
        if (voucherId == null) {
            Toast.makeText(this, "Không thể tạo voucher.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> selectedProductIds = selectedProducts.stream().map(Product::getId).collect(Collectors.toList());

        Voucher voucher = new Voucher(voucherId, title, percentage, selectedProductIds);

        // Create a list of tasks to update all products and save the voucher
        List<Task<Void>> tasks = new ArrayList<>();

        // Task to save the voucher
        tasks.add(vouchersRef.child(voucherId).setValue(voucher));

        // Tasks to update each product
        for (String productId : selectedProductIds) {
            Map<String, Object> productUpdate = new HashMap<>();
            productUpdate.put("discountPercentage", percentage);
            tasks.add(productsRef.child(productId).updateChildren(productUpdate));
        }

        // Wait for all tasks to complete
        Tasks.whenAll(tasks).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(VoucherManagementActivity.this, "Tạo voucher và cập nhật sản phẩm thành công!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(VoucherManagementActivity.this, "Đã có lỗi xảy ra.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
