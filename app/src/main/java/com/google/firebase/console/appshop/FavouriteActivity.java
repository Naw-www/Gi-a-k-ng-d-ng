package com.google.firebase.console.appshop;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.console.appshop.model.Product;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FavouriteActivity extends AppCompatActivity {

    private ListView lvFavouriteProducts;
    private FavouriteAdapter adapter;
    private DatabaseReference mUserFavouritesRef;
    private DatabaseReference mProductsRef;

    private final Map<String, Product> allProductsMap = new HashMap<>();
    private final List<Product> favouriteProductList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.favourite);

        Toolbar toolbar = findViewById(R.id.toolbar_favourite);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Sản phẩm yêu thích");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        setupListView();

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            mUserFavouritesRef = FirebaseDatabase.getInstance().getReference("Users").child(currentUser.getUid()).child("favourites");
            mProductsRef = FirebaseDatabase.getInstance().getReference("Products");
            loadAllProductsAndThenFavourites();
        } else {
            Toast.makeText(this, "Vui lòng đăng nhập", Toast.LENGTH_SHORT).show();
            finish();
        }

        lvFavouriteProducts.setOnItemClickListener((parent, view, position, id) -> {
            Product selectedProduct = favouriteProductList.get(position);
            Intent intent = new Intent(FavouriteActivity.this, DetailActivity.class);
            intent.putExtra("productId", selectedProduct.getId());
            startActivity(intent);
        });
    }

    private void setupListView() {
        lvFavouriteProducts = findViewById(R.id.lv_favourite_products);
        adapter = new FavouriteAdapter(this, favouriteProductList);
        lvFavouriteProducts.setAdapter(adapter);
    }

    private void loadAllProductsAndThenFavourites() {
        mProductsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot productsSnapshot) {
                allProductsMap.clear();
                for (DataSnapshot productSnapshot : productsSnapshot.getChildren()) {
                    Product product = productSnapshot.getValue(Product.class);
                    if (product != null) {
                        product.setId(productSnapshot.getKey());
                        allProductsMap.put(productSnapshot.getKey(), product);
                    }
                }
                listenForFavouriteChanges();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(FavouriteActivity.this, "Lỗi tải dữ liệu sản phẩm.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void listenForFavouriteChanges() {
        mUserFavouritesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot favouriteIdsSnapshot) {
                favouriteProductList.clear();
                for (DataSnapshot idSnapshot : favouriteIdsSnapshot.getChildren()) {
                    Product product = allProductsMap.get(idSnapshot.getKey());
                    if (product != null) {
                        favouriteProductList.add(product);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(FavouriteActivity.this, "Lỗi tải danh sách yêu thích.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
