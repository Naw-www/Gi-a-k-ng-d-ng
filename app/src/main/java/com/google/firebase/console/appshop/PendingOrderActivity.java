package com.google.firebase.console.appshop;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.console.appshop.model.Order;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PendingOrderActivity extends AppCompatActivity {

    private ListView lvPendingOrders;
    private AdminOrderAdapter adapter;
    private List<Order> orderList;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pending_order);

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar_pending_order);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Đơn hàng chờ xử lý");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        lvPendingOrders = findViewById(R.id.lv_pending_orders);
        orderList = new ArrayList<>();
        adapter = new AdminOrderAdapter(this, orderList);
        lvPendingOrders.setAdapter(adapter);

        mDatabase = FirebaseDatabase.getInstance().getReference("Orders");

        loadPendingOrders();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadPendingOrders() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                orderList.clear();
                for (DataSnapshot userSnapshot : dataSnapshot.getChildren()) {
                    for (DataSnapshot orderSnapshot : userSnapshot.getChildren()) {
                        Order order = orderSnapshot.getValue(Order.class);
                        if (order != null && order.getStatus() != null) {
                            String status = order.getStatus();
                            if ("Chờ xác nhận".equalsIgnoreCase(status) || "Đã xác nhận".equalsIgnoreCase(status) || "Đang giao hàng".equalsIgnoreCase(status)) {
                                orderList.add(order);
                            }
                        }
                    }
                }
                Collections.sort(orderList, (o1, o2) -> Long.compare(o2.getCreatedAt(), o1.getCreatedAt()));
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(PendingOrderActivity.this, "Failed to load pending orders.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
