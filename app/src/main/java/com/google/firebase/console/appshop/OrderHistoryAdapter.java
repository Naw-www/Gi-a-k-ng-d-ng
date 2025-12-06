package com.google.firebase.console.appshop;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.console.appshop.model.CartItem;
import com.google.firebase.console.appshop.model.Order;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class OrderHistoryAdapter extends ArrayAdapter<Order> {

    public OrderHistoryAdapter(@NonNull Context context, @NonNull List<Order> orders) {
        super(context, 0, orders);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.list_item_order, parent, false);
        }

        Order order = getItem(position);

        TextView tvOrderDate = convertView.findViewById(R.id.tv_order_date);
        TextView tvOrderTotal = convertView.findViewById(R.id.tv_order_total);
        TextView tvOrderStatus = convertView.findViewById(R.id.tv_order_status);
        TextView tvOrderCancelReason = convertView.findViewById(R.id.tv_order_cancel_reason);
        LinearLayout llOrderItemsContainer = convertView.findViewById(R.id.ll_order_items_container);

        if (order != null) {
            tvOrderDate.setText("Ngày đặt: " + formatDate(order.getCreatedAt()));
            NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            tvOrderTotal.setText("Tổng tiền: " + currencyFormat.format(order.getTotal()));
            tvOrderStatus.setText("Trạng thái: " + order.getStatus());

            if ("Đã hủy".equalsIgnoreCase(order.getStatus())) {
                tvOrderCancelReason.setVisibility(View.VISIBLE);
                tvOrderCancelReason.setText("Lý do hủy: " + order.getCancelReason());
            } else {
                tvOrderCancelReason.setVisibility(View.GONE);
            }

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
        }

        return convertView;
    }

    private String formatDate(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
}
