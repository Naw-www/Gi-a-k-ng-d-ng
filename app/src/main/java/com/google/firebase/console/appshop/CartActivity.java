package com.google.firebase.console.appshop;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.console.appshop.model.CartItem;
import com.google.firebase.console.appshop.model.Order;
import com.google.firebase.console.appshop.model.User;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CartActivity extends AppCompatActivity implements CartAdapter.OnCartAction_Listener {

    private RecyclerView rvCartItems;
    private Button btnCheckout;
    private TextView tvTotalPrice;
    private CheckBox cbSelectAll;
    private CartAdapter adapter;
    private List<CartItem> cartItemList;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;
    private double totalSelectedPrice = 0.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.cart);

        Toolbar toolbar = findViewById(R.id.toolbar_cart);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        rvCartItems = findViewById(R.id.rv_cart_items);
        btnCheckout = findViewById(R.id.btn_checkout);
        tvTotalPrice = findViewById(R.id.tv_total_price);
        cbSelectAll = findViewById(R.id.cb_select_all);

        cartItemList = new ArrayList<>();
        rvCartItems.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CartAdapter(this, cartItemList, this);
        rvCartItems.setAdapter(adapter);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        mDatabase = FirebaseDatabase.getInstance().getReference();
        DatabaseReference cartRef = mDatabase.child("Carts").child(currentUser.getUid());

        cartRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                cartItemList.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    CartItem item = snapshot.getValue(CartItem.class);
                    if (item != null && item.getId() != null) {
                        cartItemList.add(item);
                    }
                }
                adapter.updateSelectedItems();
                adapter.notifyDataSetChanged();
                onItemSelectionChanged(adapter.getSelectedItems());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(CartActivity.this, "Failed to load cart.", Toast.LENGTH_SHORT).show();
            }
        });

        cbSelectAll.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (buttonView.isPressed()) {
                adapter.selectAll(isChecked);
            }
        });

        btnCheckout.setOnClickListener(v -> {
            if (adapter.getSelectedItems().isEmpty()) {
                Toast.makeText(CartActivity.this, "Please select items to checkout.", Toast.LENGTH_SHORT).show();
                return;
            }
            showConfirmCheckoutDialog();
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

    @Override
    public void onItemSelectionChanged(List<CartItem> selectedItems) {
        totalSelectedPrice = 0.0;
        for (CartItem item : selectedItems) {
            totalSelectedPrice += item.getPrice() * item.getQuantity();
        }
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
        tvTotalPrice.setText(currencyFormat.format(totalSelectedPrice));

        if (cartItemList.isEmpty()) {
            cbSelectAll.setChecked(false);
        } else {
            cbSelectAll.setChecked(selectedItems.size() == cartItemList.size());
        }
    }

    private void showConfirmCheckoutDialog() {
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser == null) return;

        DatabaseReference userRef = mDatabase.child("Users").child(firebaseUser.getUid());
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user == null) {
                    Toast.makeText(CartActivity.this, "User data not found.", Toast.LENGTH_SHORT).show();
                    return;
                }

                AlertDialog.Builder builder = new AlertDialog.Builder(CartActivity.this);
                View view = LayoutInflater.from(CartActivity.this).inflate(R.layout.dialog_confirm_checkout, null);
                builder.setView(view);
                final AlertDialog dialog = builder.create();

                // Find views
                TextView tvDialogTotalPrice = view.findViewById(R.id.tv_dialog_total_price);
                TextView tvCustomerName = view.findViewById(R.id.tv_customer_name);
                TextView tvCustomerAddress = view.findViewById(R.id.tv_customer_address);
                TextView tvCustomerPhone = view.findViewById(R.id.tv_customer_phone);
                LinearLayout llOrderItemsContainer = view.findViewById(R.id.ll_order_items_container);
                Button btnCancel = view.findViewById(R.id.btn_dialog_cancel);
                Button btnConfirm = view.findViewById(R.id.btn_dialog_confirm);

                NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));

                // Populate the dialog with correct data
                tvDialogTotalPrice.setText(currencyFormat.format(totalSelectedPrice));
                tvCustomerName.setText("Người nhận: " + user.getName());
                tvCustomerAddress.setText("Địa chỉ: " + (TextUtils.isEmpty(user.getAddress()) ? "" : user.getAddress()));
                tvCustomerPhone.setText("Liên hệ: " + (TextUtils.isEmpty(user.getPhone()) ? "" : user.getPhone()));

                // Populate order items
                llOrderItemsContainer.removeAllViews();
                for (CartItem item : adapter.getSelectedItems()) {
                    View itemView = LayoutInflater.from(CartActivity.this).inflate(R.layout.dialog_order_item, llOrderItemsContainer, false);
                    TextView tvItemQuantity = itemView.findViewById(R.id.tv_item_quantity);
                    TextView tvItemName = itemView.findViewById(R.id.tv_item_name);
                    TextView tvItemTotalPrice = itemView.findViewById(R.id.tv_item_total_price);

                    tvItemQuantity.setText(item.getQuantity() + "x");
                    tvItemName.setText(item.getName());
                    tvItemTotalPrice.setText(currencyFormat.format(item.getPrice() * item.getQuantity()));
                    llOrderItemsContainer.addView(itemView);
                }

                // Set button listeners
                btnCancel.setOnClickListener(v -> dialog.dismiss());
                btnConfirm.setOnClickListener(v -> {
                    // Check for missing info
                    if (TextUtils.isEmpty(user.getAddress()) || TextUtils.isEmpty(user.getPhone())) {
                        dialog.dismiss(); // Dismiss the confirmation dialog
                        showUpdateInfoDialog(userRef, () -> showConfirmCheckoutDialog());
                    } else {
                        processPayment();
                        dialog.dismiss();
                    }
                });

                dialog.show();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(CartActivity.this, "Failed to retrieve user data.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showUpdateInfoDialog(DatabaseReference userRef, Runnable onUpdateSuccess) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_update_user_info, null);
        builder.setView(view);
        final AlertDialog dialog = builder.create();

        TextInputEditText etAddress = view.findViewById(R.id.et_address);
        TextInputEditText etPhone = view.findViewById(R.id.et_phone);
        Button btnCancel = view.findViewById(R.id.btn_update_cancel);
        Button btnConfirm = view.findViewById(R.id.btn_update_confirm);

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            String address = etAddress.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();

            if (TextUtils.isEmpty(address) || TextUtils.isEmpty(phone)) {
                Toast.makeText(this, "Address and phone cannot be empty.", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> updates = new HashMap<>();
            updates.put("address", address);
            updates.put("phone", phone);

            userRef.updateChildren(updates).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(this, "Info updated successfully!", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                    if (onUpdateSuccess != null) {
                        onUpdateSuccess.run(); // Re-open the confirmation dialog
                    }
                } else {
                    Toast.makeText(this, "Failed to update info.", Toast.LENGTH_SHORT).show();
                }
            });
        });

        dialog.show();
    }

    private void processPayment() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        DatabaseReference userRef = mDatabase.child("Users").child(user.getUid());

        userRef.child("walletBalance").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Double currentBalance = snapshot.getValue(Double.class);
                if (currentBalance == null) currentBalance = 0.0;

                double newBalance = currentBalance - totalSelectedPrice;
                userRef.child("walletBalance").setValue(newBalance);

                createOrderAndClearCart(user.getUid(), adapter.getSelectedItems());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(CartActivity.this, "Error processing payment.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void createOrderAndClearCart(String userId, List<CartItem> itemsToOrder) {
        DatabaseReference dbRef = FirebaseDatabase.getInstance().getReference();
        DatabaseReference orderRef = dbRef.child("Orders").child(userId).push();
        String orderId = orderRef.getKey();

        if (orderId == null) {
            Toast.makeText(CartActivity.this, "Failed to create order.", Toast.LENGTH_SHORT).show();
            return;
        }

        Order newOrder = new Order(orderId, userId, new ArrayList<>(itemsToOrder), totalSelectedPrice, "Chờ xác nhận", null, System.currentTimeMillis());

        orderRef.setValue(newOrder).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                DatabaseReference cartRef = dbRef.child("Carts").child(userId);
                for (CartItem item : itemsToOrder) {
                    cartRef.child(item.getId()).removeValue();
                }
                Toast.makeText(CartActivity.this, "Checkout successful! Order has been placed.", Toast.LENGTH_LONG).show();
                finish();
            } else {
                Toast.makeText(CartActivity.this, "Failed to create order.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onTotalPriceChanged(double newTotal) {
        // This can be left empty
    }
}
