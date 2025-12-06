package com.google.firebase.console.appshop;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.Menu;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.console.appshop.model.CartItem;
import com.google.firebase.console.appshop.model.Order;
import com.google.firebase.console.appshop.model.Product;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class HomeActivity extends AppCompatActivity {

    private RecyclerView rvProducts;
    private ProductAdapter adapter;
    private List<Product> productList;
    private List<Product> filteredList;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;
    private EditText etSearch;
    private ImageView ivFilter;
    private BottomNavigationView bottomNav;

    private List<String> sortedCategories = new ArrayList<>();
    private String selectedCategory = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.home);

        rvProducts = findViewById(R.id.rv_products);
        etSearch = findViewById(R.id.et_search);
        ivFilter = findViewById(R.id.iv_filter);
        bottomNav = findViewById(R.id.bottom_navigation_view);

        productList = new ArrayList<>();
        filteredList = new ArrayList<>();
        adapter = new ProductAdapter(this, filteredList);
        rvProducts.setAdapter(adapter);

        mDatabase = FirebaseDatabase.getInstance().getReference();
        mAuth = FirebaseAuth.getInstance();

        loadHomePageData();
        setupSearch();
        setupFilterButton();
        setupBottomNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNav.setSelectedItemId(R.id.nav_home);
    }

    private void setupBottomNavigation() {
        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_cart) {
                startActivity(new Intent(HomeActivity.this, CartActivity.class));
                return true;
            } else if (itemId == R.id.nav_profile) {
                startActivity(new Intent(HomeActivity.this, ProfileActivity.class));
                return true;
            } else if (itemId == R.id.nav_home) {
                return true;
            } else if (itemId == R.id.nav_favorites) {
                startActivity(new Intent(HomeActivity.this, FavouriteActivity.class));
                return true;
            }
            return false;
        });
    }

    private void loadHomePageData() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            loadAllProductsAndCategories(new HashSet<>());
            return;
        }

        String userId = currentUser.getUid();
        mDatabase.child("Orders").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                Set<String> orderedProductIds = new HashSet<>();
                if (dataSnapshot.exists()) {
                    for (DataSnapshot orderSnapshot : dataSnapshot.getChildren()) {
                        Order order = orderSnapshot.getValue(Order.class);
                        if (order != null && order.getItems() != null) {
                            for (CartItem item : order.getItems()) {
                                if (item.getProductId() != null) {
                                    orderedProductIds.add(item.getProductId());
                                }
                            }
                        }
                    }
                }
                loadAllProductsAndCategories(orderedProductIds);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                loadAllProductsAndCategories(new HashSet<>());
            }
        });
    }

    private void loadAllProductsAndCategories(Set<String> orderedProductIds) {
        mDatabase.child("Products").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<Product> allProducts = new ArrayList<>();
                Set<String> allCategories = new LinkedHashSet<>();
                Set<String> preferredCategories = new LinkedHashSet<>();

                for (DataSnapshot postSnapshot : dataSnapshot.getChildren()) {
                    Product product = postSnapshot.getValue(Product.class);
                    if (product != null && !product.isHidden()) { // Only add visible products
                        product.setId(postSnapshot.getKey());
                        allProducts.add(product);
                        if (product.getCategory() != null && !product.getCategory().isEmpty()) {
                            allCategories.add(product.getCategory());
                            if (orderedProductIds.contains(product.getId())) {
                                preferredCategories.add(product.getCategory());
                            }
                        }
                    }
                }

                // Sort products: purchased items first
                productList.clear();
                List<Product> purchasedProducts = allProducts.stream()
                        .filter(p -> orderedProductIds.contains(p.getId()))
                        .collect(Collectors.toList());
                List<Product> otherProducts = allProducts.stream()
                        .filter(p -> !orderedProductIds.contains(p.getId()))
                        .collect(Collectors.toList());

                productList.addAll(purchasedProducts);
                productList.addAll(otherProducts);

                // Create the sorted category list for the filter popup
                sortedCategories.clear();
                sortedCategories.add("All");
                sortedCategories.addAll(preferredCategories);
                allCategories.removeAll(preferredCategories);
                sortedCategories.addAll(allCategories);

                filterProducts();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                // Handle error
            }
        });
    }


    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterProducts();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupFilterButton() {
        ivFilter.setOnClickListener(this::showCategoryFilterPopup);
    }

    private void showCategoryFilterPopup(View v) {
        PopupMenu popup = new PopupMenu(this, v);

        if (sortedCategories.isEmpty()) {
            popup.getMenu().add("Loading...");
        } else {
            for (String category : sortedCategories) {
                SpannableString categoryItem = new SpannableString(category);
                categoryItem.setSpan(new ForegroundColorSpan(Color.BLACK), 0, categoryItem.length(), 0);
                popup.getMenu().add(Menu.NONE, Menu.NONE, Menu.NONE, categoryItem);
            }
        }

        popup.setOnMenuItemClickListener(item -> {
            selectedCategory = item.getTitle().toString();
            filterProducts();
            return true;
        });
        popup.show();
    }

    private String unaccent(String text) {
        if (text == null) {
            return "";
        }
        String nfdNormalizedString = Normalizer.normalize(text, Normalizer.Form.NFD);
        Pattern pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        return pattern.matcher(nfdNormalizedString).replaceAll("");
    }

    private void filterProducts() {
        String searchText = unaccent(etSearch.getText().toString().toLowerCase());
        filteredList.clear();

        for (Product product : productList) {
            boolean matchesCategoryFilter = "All".equals(selectedCategory) || (product.getCategory() != null && product.getCategory().equalsIgnoreCase(selectedCategory));
            
            String productNameUnaccented = unaccent(product.getName().toLowerCase());
            String productCategoryUnaccented = product.getCategory() != null ? unaccent(product.getCategory().toLowerCase()) : "";

            boolean matchesSearch = searchText.isEmpty() || 
                                    productNameUnaccented.contains(searchText) || 
                                    productCategoryUnaccented.contains(searchText);

            if (matchesCategoryFilter && matchesSearch) {
                filteredList.add(product);
            }
        }
        adapter.notifyDataSetChanged();
    }
}
