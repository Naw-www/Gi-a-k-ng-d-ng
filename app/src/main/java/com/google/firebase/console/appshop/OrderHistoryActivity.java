package com.google.firebase.console.appshop;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.console.appshop.model.Order;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class OrderHistoryActivity extends AppCompatActivity {

    private ListView lvOrderHistory;
    private TextView tvPendingOrdersCount;
    private OrderHistoryAdapter adapter;
    private List<Order> orderList;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_history);

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar_order_history);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Lịch sử đặt hàng");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true); // Show back button
        }

        lvOrderHistory = findViewById(R.id.lv_order_history);
        tvPendingOrdersCount = findViewById(R.id.tv_pending_orders_count);
        orderList = new ArrayList<>();
        adapter = new OrderHistoryAdapter(this, orderList);
        lvOrderHistory.setAdapter(adapter);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        mDatabase = FirebaseDatabase.getInstance().getReference("Orders").child(currentUser.getUid());

        loadOrderHistory();
    }

    private void loadOrderHistory() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                orderList.clear();
                int pendingOrders = 0;
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Order order = snapshot.getValue(Order.class);
                    if (order != null) {
                        orderList.add(order);
                        String status = order.getStatus();
                        // An order is pending if its status is null, or not "Hoàn thành" and not "Đã hủy"
                        if (status == null || (!"Hoàn thành".equalsIgnoreCase(status.trim()) && !"Đã hủy".equalsIgnoreCase(status.trim()))) {
                            pendingOrders++;
                        }
                    }
                }
                tvPendingOrdersCount.setText("Đơn hàng đang chờ xử lý: " + pendingOrders);
                Collections.sort(orderList, (o1, o2) -> Long.compare(o2.getCreatedAt(), o1.getCreatedAt()));
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(OrderHistoryActivity.this, "Failed to load order history.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Handle back button click
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
