package com.google.firebase.console.appshop;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.console.appshop.model.Product;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class AddProductActivity extends AppCompatActivity {

    private EditText etProductName, etProductPrice, etProductCategory, etProductImageUrl, etProductDescription;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.add_product);

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar_add_product);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Thêm sản phẩm");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        mDatabase = FirebaseDatabase.getInstance().getReference("Products");

        etProductName = findViewById(R.id.et_product_name_add);
        etProductPrice = findViewById(R.id.et_product_price_add);
        etProductCategory = findViewById(R.id.et_product_category_add);
        etProductImageUrl = findViewById(R.id.et_product_image_url_add);
        etProductDescription = findViewById(R.id.et_product_description_add);
        Button btnAddProduct = findViewById(R.id.btn_add_product);
        Button btnViewProductList = findViewById(R.id.btn_view_product_list);

        btnAddProduct.setOnClickListener(v -> addProduct());
        btnViewProductList.setOnClickListener(v -> startActivity(new Intent(AddProductActivity.this, ProductListActivity.class)));
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void addProduct() {
        String name = etProductName.getText().toString().trim();
        String priceStr = etProductPrice.getText().toString().trim();
        String category = etProductCategory.getText().toString().trim();
        String imageUrl = etProductImageUrl.getText().toString().trim();
        String description = etProductDescription.getText().toString().trim();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(priceStr) || TextUtils.isEmpty(category)) {
            Toast.makeText(this, "Vui lòng điền đầy đủ các trường bắt buộc", Toast.LENGTH_SHORT).show();
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceStr.replace(',', '.'));
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Giá tiền không hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }

        String id = mDatabase.push().getKey();

        Product product = new Product(id, name, price, category, imageUrl, description, 4.5);

        if (id != null) {
            mDatabase.child(id).setValue(product).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(AddProductActivity.this, "Thêm sản phẩm thành công", Toast.LENGTH_SHORT).show();
                    // Clear fields after adding
                    etProductName.setText("");
                    etProductPrice.setText("");
                    etProductCategory.setText("");
                    etProductImageUrl.setText("");
                    etProductDescription.setText("");
                } else {
                    Toast.makeText(AddProductActivity.this, "Thêm sản phẩm thất bại", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
}
