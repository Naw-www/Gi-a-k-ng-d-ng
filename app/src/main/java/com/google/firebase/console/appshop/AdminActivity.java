package com.google.firebase.console.appshop;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.console.appshop.model.CartItem;
import com.google.firebase.console.appshop.model.Order;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminActivity extends AppCompatActivity {

    private CardView btnManageProducts, btnManageOrders, btnManageUsers, btnManageComments, cardBestSeller, btnPendingOrders, btnManageVouchers, btnViewVouchers;
    private Button btnSwitchToUserView;
    private TextView tvPendingOrdersCount, tvBestSellerName, tvRevenueAmount, tvRevenueComparison;
    private DatabaseReference mDatabase;
    private List<BestSellerAdapter.BestSellerItem> bestSellerList = new ArrayList<>();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.admin);

        // --- Find Views ---
        btnManageProducts = findViewById(R.id.btn_manage_products);
        btnManageOrders = findViewById(R.id.btn_manage_orders);
        btnManageUsers = findViewById(R.id.btn_manage_users);
        btnManageComments = findViewById(R.id.btn_manage_comments);
        btnSwitchToUserView = findViewById(R.id.btn_switch_to_user_view);
        tvPendingOrdersCount = findViewById(R.id.tv_pending_orders_count);
        tvBestSellerName = findViewById(R.id.tv_best_seller_name);
        cardBestSeller = findViewById(R.id.card_best_seller);
        tvRevenueAmount = findViewById(R.id.tv_revenue_amount);
        tvRevenueComparison = findViewById(R.id.tv_revenue_comparison);
        btnPendingOrders = findViewById(R.id.btn_pending_orders);
        btnManageVouchers = findViewById(R.id.btn_manage_vouchers);
        btnViewVouchers = findViewById(R.id.btn_view_vouchers);

        // --- Initialize Firebase ---
        mDatabase = FirebaseDatabase.getInstance().getReference();

        // --- Set Click Listeners ---
        btnManageProducts.setOnClickListener(v -> startActivity(new Intent(AdminActivity.this, AddProductActivity.class)));
        btnManageOrders.setOnClickListener(v -> startActivity(new Intent(AdminActivity.this, AdminOrderManagementActivity.class)));
        btnManageUsers.setOnClickListener(v -> startActivity(new Intent(AdminActivity.this, UserManagementActivity.class)));
        btnManageComments.setOnClickListener(v -> startActivity(new Intent(AdminActivity.this, CommentManagementActivity.class)));
        btnSwitchToUserView.setOnClickListener(v -> {
            Intent intent = new Intent(AdminActivity.this, HomeActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(intent);
        });

        if (cardBestSeller != null) {
            cardBestSeller.setOnClickListener(v -> showBestSellersDialog());
        }

        btnPendingOrders.setOnClickListener(v -> startActivity(new Intent(AdminActivity.this, PendingOrderActivity.class)));
        btnManageVouchers.setOnClickListener(v -> startActivity(new Intent(AdminActivity.this, VoucherManagementActivity.class)));
        btnViewVouchers.setOnClickListener(v -> startActivity(new Intent(AdminActivity.this, VoucherListActivity.class)));


        // --- Load Initial Data ---
        loadDashboardData();
    }

    private void loadDashboardData() {
        mDatabase.child("Orders").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                int pendingOrdersCount = 0;
                double todayRevenue = 0;
                double yesterdayRevenue = 0;
                Map<String, Integer> productSales = new HashMap<>();
                Map<String, String> productIdToNameMap = new HashMap<>();

                // Get timestamps for today and yesterday
                Calendar todayCal = Calendar.getInstance();
                todayCal.set(Calendar.HOUR_OF_DAY, 0); todayCal.set(Calendar.MINUTE, 0); todayCal.set(Calendar.SECOND, 0); todayCal.set(Calendar.MILLISECOND, 0);
                long todayStartTimestamp = todayCal.getTimeInMillis();

                Calendar yesterdayCal = Calendar.getInstance();
                yesterdayCal.add(Calendar.DAY_OF_YEAR, -1);
                yesterdayCal.set(Calendar.HOUR_OF_DAY, 0); yesterdayCal.set(Calendar.MINUTE, 0); yesterdayCal.set(Calendar.SECOND, 0); yesterdayCal.set(Calendar.MILLISECOND, 0);
                long yesterdayStartTimestamp = yesterdayCal.getTimeInMillis();


                for (DataSnapshot userSnapshot : dataSnapshot.getChildren()) {
                    for (DataSnapshot orderSnapshot : userSnapshot.getChildren()) {
                        Order order = orderSnapshot.getValue(Order.class);
                        if (order != null && order.getStatus() != null) {
                            // Count pending orders
                            String status = order.getStatus();
                            if ("Chờ xác nhận".equalsIgnoreCase(status) || "Đã xác nhận".equalsIgnoreCase(status) || "Đang giao hàng".equalsIgnoreCase(status)) {
                                pendingOrdersCount++;
                            }

                            // Process "done" orders for revenue and best sellers
                            if ("Hoàn thành".equalsIgnoreCase(status)) {
                                long orderTimestamp = order.getCreatedAt();
                                // Calculate revenue
                                if (orderTimestamp >= todayStartTimestamp) {
                                    todayRevenue += order.getTotal();
                                } else if (orderTimestamp >= yesterdayStartTimestamp && orderTimestamp < todayStartTimestamp) {
                                    yesterdayRevenue += order.getTotal();
                                }

                                // Aggregate sales for best sellers
                                if(order.getItems() != null) {
                                    for (CartItem item : order.getItems()) {
                                        productSales.put(item.getProductId(), productSales.getOrDefault(item.getProductId(), 0) + item.getQuantity());
                                        productIdToNameMap.putIfAbsent(item.getProductId(), item.getName());
                                    }
                                }
                            }
                        }
                    }
                }

                // --- Update UI ---
                updatePendingOrders(pendingOrdersCount);
                updateRevenueCard(todayRevenue, yesterdayRevenue);
                updateBestSellerCard(productSales, productIdToNameMap);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(AdminActivity.this, "Failed to load dashboard data.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updatePendingOrders(int count) {
        tvPendingOrdersCount.setText(String.format(Locale.US, "%02d", count));
    }

    private void updateRevenueCard(double todayRevenue, double yesterdayRevenue) {
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
        tvRevenueAmount.setText(currencyFormat.format(todayRevenue));

        String comparisonText;
        if (yesterdayRevenue > 0) {
            double percentageChange = ((todayRevenue - yesterdayRevenue) / yesterdayRevenue) * 100;
            String sign = percentageChange >= 0 ? "+" : "";
            String emoji = percentageChange >= 0 ? "📈" : "📉";
            comparisonText = String.format(Locale.US, "So với hôm qua: %s%.1f%% %s", sign, percentageChange, emoji);
        } else if (todayRevenue > 0) {
            comparisonText = "Hôm qua không có doanh thu";
        } else {
            comparisonText = "Chưa có doanh thu hôm nay";
        }
        tvRevenueComparison.setText(comparisonText);
    }

    private void updateBestSellerCard(Map<String, Integer> productSales, Map<String, String> productIdToNameMap) {
        bestSellerList.clear();
        for (Map.Entry<String, Integer> entry : productSales.entrySet()) {
            String productName = productIdToNameMap.get(entry.getKey());
            if(productName != null) {
                bestSellerList.add(new BestSellerAdapter.BestSellerItem(productName, entry.getValue()));
            }
        }

        bestSellerList.sort((o1, o2) -> Integer.compare(o2.getQuantitySold(), o1.getQuantitySold()));

        if (!bestSellerList.isEmpty()) {
            tvBestSellerName.setText(bestSellerList.get(0).getProductName());
        } else {
            tvBestSellerName.setText("Chưa có");
        }
    }


    private void showBestSellersDialog() {
        if (bestSellerList.isEmpty()) {
            Toast.makeText(this, "Chưa có dữ liệu sản phẩm bán chạy.", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_best_sellers, null);
        builder.setView(dialogView);

        RecyclerView rvBestSellers = dialogView.findViewById(R.id.rv_best_sellers);
        rvBestSellers.setLayoutManager(new LinearLayoutManager(this));
        BestSellerAdapter adapter = new BestSellerAdapter(bestSellerList);
        rvBestSellers.setAdapter(adapter);

        AlertDialog dialog = builder.create();
        dialog.show();
    }
}
