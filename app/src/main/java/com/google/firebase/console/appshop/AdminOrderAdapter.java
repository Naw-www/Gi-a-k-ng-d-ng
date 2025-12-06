package com.google.firebase.console.appshop;

import android.app.AlertDialog;
import android.content.Context;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.console.appshop.model.CartItem;
import com.google.firebase.console.appshop.model.Order;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminOrderAdapter extends ArrayAdapter<Order> {

    private final List<String> statusOptions = Arrays.asList("Chờ xác nhận", "Đã xác nhận", "Đang giao hàng", "Hoàn thành", "Đã hủy");

    public AdminOrderAdapter(@NonNull Context context, @NonNull List<Order> orders) {
        super(context, 0, orders);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.list_item_order_admin, parent, false);
        }

        Order order = getItem(position);

        TextView tvUser = convertView.findViewById(R.id.tv_admin_order_user);
        TextView tvDate = convertView.findViewById(R.id.tv_admin_order_date);
        TextView tvTotal = convertView.findViewById(R.id.tv_admin_order_total);
        Spinner statusSpinner = convertView.findViewById(R.id.spinner_order_status);
        LinearLayout llOrderItemsContainer = convertView.findViewById(R.id.ll_admin_order_items_container);

        if (order != null) {
            // Fetch and set user email
            FirebaseDatabase.getInstance().getReference("Users").child(order.getUserId()).child("email")
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            tvUser.setText("Khách hàng: " + snapshot.getValue(String.class));
                        }
                        @Override
                        public void onCancelled(@NonNull DatabaseError error) { /* Handle error */ }
                    });

            tvDate.setText("Ngày đặt: " + formatDate(order.getCreatedAt()));
            NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            tvTotal.setText("Tổng tiền: " + currencyFormat.format(order.getTotal()));

            // Populate order items
            llOrderItemsContainer.removeAllViews();
            if (order.getItems() != null) {
                for (CartItem item : order.getItems()) {
                    View itemView = LayoutInflater.from(getContext()).inflate(R.layout.list_item_order_detail, llOrderItemsContainer, false);
                    TextView tvItemQuantity = itemView.findViewById(R.id.tv_item_quantity);
                    TextView tvItemName = itemView.findViewById(R.id.tv_item_name);
                    TextView tvItemPrice = itemView.findViewById(R.id.tv_item_price);

                    tvItemQuantity.setText(String.format(Locale.US, "%dx", item.getQuantity()));
                    tvItemName.setText(item.getName());
                    tvItemPrice.setText(currencyFormat.format(item.getPrice()));

                    llOrderItemsContainer.addView(itemView);
                }
            }

            // Setup Spinner
            ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, statusOptions);
            spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            statusSpinner.setAdapter(spinnerAdapter);

            // Set current status
            int currentStatusPosition = statusOptions.indexOf(order.getStatus());
            if (currentStatusPosition >= 0) {
                statusSpinner.setSelection(currentStatusPosition, false); // false to prevent onItemSelected from firing initially
            }

            statusSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                    String newStatus = (String) parent.getItemAtPosition(pos);
                    String currentStatus = order.getStatus();

                    if (newStatus.equals(currentStatus)) {
                        return; // No change
                    }
                    int newStatusIndex = statusOptions.indexOf(newStatus);
                    int currentStatusIndex = statusOptions.indexOf(currentStatus);

                    if (currentStatusIndex >= statusOptions.indexOf("Hoàn thành")) { // Already done or canceled
                        Toast.makeText(getContext(), "Không thể thay đổi trạng thái của đơn hàng đã hoàn thành hoặc đã hủy.", Toast.LENGTH_SHORT).show();
                        statusSpinner.setSelection(currentStatusIndex, false);
                        return;
                    }
                    
                    if (newStatusIndex < currentStatusIndex && !newStatus.equals("Đã hủy")) {
                        Toast.makeText(getContext(), "Không thể quay lại trạng thái trước đó.", Toast.LENGTH_SHORT).show();
                        statusSpinner.setSelection(currentStatusIndex, false);
                        return;
                    }

                    if ("Đã hủy".equals(newStatus)) {
                        showCancelReasonDialog(order, newStatus, () -> statusSpinner.setSelection(statusOptions.indexOf(currentStatus), false));
                    } else {
                        updateOrderStatus(order, newStatus, null);
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) { /* Do nothing */ }
            });
        }

        return convertView;
    }

    private void showCancelReasonDialog(Order order, String newStatus, Runnable onCancel) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Lý do hủy đơn hàng");

        final EditText input = new EditText(getContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        builder.setView(input);

        builder.setPositiveButton("OK", (dialog, which) -> {
            String reason = input.getText().toString().trim();
            if (reason.isEmpty()) {
                Toast.makeText(getContext(), "Vui lòng nhập lý do hủy", Toast.LENGTH_SHORT).show();
                onCancel.run(); // Revert spinner
            } else {
                updateOrderStatus(order, newStatus, reason);
            }
        });
        builder.setNegativeButton("Hủy", (dialog, which) -> {
            dialog.cancel();
            onCancel.run(); // Revert spinner
        });
        builder.setOnCancelListener(dialog -> onCancel.run());

        builder.show();
    }

    private void updateOrderStatus(Order order, String newStatus, @Nullable String cancelReason) {
        DatabaseReference orderRef = FirebaseDatabase.getInstance().getReference("Orders")
                .child(order.getUserId())
                .child(order.getId());

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        if (cancelReason != null) {
            updates.put("cancelReason", cancelReason);
        }

        orderRef.updateChildren(updates)
                .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Cập nhật trạng thái thành công", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Cập nhật trạng thái thất bại", Toast.LENGTH_SHORT).show());
    }

    private String formatDate(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
}
