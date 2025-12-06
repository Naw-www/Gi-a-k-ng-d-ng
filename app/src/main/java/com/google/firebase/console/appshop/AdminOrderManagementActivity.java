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

public class AdminOrderManagementActivity extends AppCompatActivity {

    private ListView lvAdminOrders;
    private AdminOrderAdapter adapter;
    private List<Order> orderList;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_order_management);

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar_admin_order_management);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Đơn hàng đã xử lý");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        lvAdminOrders = findViewById(R.id.lv_admin_orders);
        orderList = new ArrayList<>();
        adapter = new AdminOrderAdapter(this, orderList);
        lvAdminOrders.setAdapter(adapter);

        mDatabase = FirebaseDatabase.getInstance().getReference("Orders");

        loadCompletedAndCanceledOrders();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadCompletedAndCanceledOrders() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                orderList.clear();
                for (DataSnapshot userSnapshot : dataSnapshot.getChildren()) {
                    for (DataSnapshot orderSnapshot : userSnapshot.getChildren()) {
                        Order order = orderSnapshot.getValue(Order.class);
                        if (order != null && order.getStatus() != null) {
                            String status = order.getStatus();
                            if ("Hoàn thành".equalsIgnoreCase(status) || "Đã hủy".equalsIgnoreCase(status)) {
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
                Toast.makeText(AdminOrderManagementActivity.this, "Failed to load orders.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
