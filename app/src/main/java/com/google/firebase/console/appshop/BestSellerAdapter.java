package com.google.firebase.console.appshop;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class BestSellerAdapter extends RecyclerView.Adapter<BestSellerAdapter.BestSellerViewHolder> {

    private List<BestSellerItem> bestSellerItems;

    public BestSellerAdapter(List<BestSellerItem> bestSellerItems) {
        this.bestSellerItems = bestSellerItems;
    }

    @NonNull
    @Override
    public BestSellerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_best_seller, parent, false);
        return new BestSellerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BestSellerViewHolder holder, int position) {
        BestSellerItem item = bestSellerItems.get(position);
        holder.tvRank.setText("#" + (position + 1));
        holder.tvProductName.setText(item.getProductName());
        holder.tvQuantitySold.setText("Đã bán: " + item.getQuantitySold());
    }

    @Override
    public int getItemCount() {
        return bestSellerItems.size();
    }

    static class BestSellerViewHolder extends RecyclerView.ViewHolder {
        TextView tvRank, tvProductName, tvQuantitySold;

        public BestSellerViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tv_rank);
            tvProductName = itemView.findViewById(R.id.tv_product_name);
            tvQuantitySold = itemView.findViewById(R.id.tv_quantity_sold);
        }
    }

    // Inner class to hold data for each best-selling item
    public static class BestSellerItem {
        private String productName;
        private int quantitySold;

        public BestSellerItem(String productName, int quantitySold) {
            this.productName = productName;
            this.quantitySold = quantitySold;
        }

        public String getProductName() {
            return productName;
        }

        public int getQuantitySold() {
            return quantitySold;
        }
    }
}
