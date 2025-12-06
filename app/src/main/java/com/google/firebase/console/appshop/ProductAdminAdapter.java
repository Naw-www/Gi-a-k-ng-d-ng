package com.google.firebase.console.appshop;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.console.appshop.model.Product;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class ProductAdminAdapter extends RecyclerView.Adapter<ProductAdminAdapter.ProductViewHolder> {

    private final Context context;
    private final List<Product> productList;

    public ProductAdminAdapter(Context context, List<Product> productList) {
        this.context = context;
        this.productList = productList;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.list_item_product_admin, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = productList.get(position);
        holder.bind(product);
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    class ProductViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivProductImage;
        private final TextView tvProductName, tvProductCategory, tvProductPrice;
        private final Button btnDelete, btnToggleVisibility;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            ivProductImage = itemView.findViewById(R.id.iv_product_image_admin);
            tvProductName = itemView.findViewById(R.id.tv_product_name_admin);
            tvProductCategory = itemView.findViewById(R.id.tv_product_category_admin);
            tvProductPrice = itemView.findViewById(R.id.tv_product_price_admin);
            btnDelete = itemView.findViewById(R.id.btn_delete_product);
            btnToggleVisibility = itemView.findViewById(R.id.btn_toggle_product_visibility);
        }

        void bind(final Product product) {
            tvProductName.setText(product.getName());
            tvProductCategory.setText(product.getCategory());
            NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            tvProductPrice.setText(currencyFormat.format(product.getPrice()));

            Glide.with(context).load(product.getImageUrl()).into(ivProductImage);

            // Set initial state for visibility button
            updateVisibilityButton(product.isHidden());

            btnDelete.setOnClickListener(v -> showDeleteConfirmationDialog(product));
            btnToggleVisibility.setOnClickListener(v -> toggleVisibility(product));
        }

        private void showDeleteConfirmationDialog(Product product) {
            new AlertDialog.Builder(context)
                    .setTitle("Xác nhận xóa")
                    .setMessage("Bạn có chắc chắn muốn xóa sản phẩm này không?")
                    .setPositiveButton("Xóa", (dialog, which) -> deleteProduct(product))
                    .setNegativeButton("Hủy", null)
                    .show();
        }

        private void deleteProduct(Product product) {
            DatabaseReference productRef = FirebaseDatabase.getInstance().getReference("Products").child(product.getId());
            productRef.removeValue().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(context, "Xóa sản phẩm thành công", Toast.LENGTH_SHORT).show();
                    // The list will be updated by the ValueEventListener in the Activity
                } else {
                    Toast.makeText(context, "Xóa sản phẩm thất bại", Toast.LENGTH_SHORT).show();
                }
            });
        }

        private void toggleVisibility(Product product) {
            DatabaseReference productRef = FirebaseDatabase.getInstance().getReference("Products").child(product.getId());
            boolean newVisibility = !product.isHidden();
            productRef.child("hidden").setValue(newVisibility).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    product.setHidden(newVisibility);
                    updateVisibilityButton(newVisibility);
                    Toast.makeText(context, newVisibility ? "Đã ẩn sản phẩm" : "Đã hiện sản phẩm", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(context, "Cập nhật trạng thái thất bại", Toast.LENGTH_SHORT).show();
                }
            });
        }
        
        private void updateVisibilityButton(boolean isHidden) {
            if (isHidden) {
                btnToggleVisibility.setText("Hiện");
            } else {
                btnToggleVisibility.setText("Ẩn");
            }
        }
    }
}
