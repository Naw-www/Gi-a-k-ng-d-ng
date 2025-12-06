package com.google.firebase.console.appshop;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.console.appshop.model.Product;

import java.util.ArrayList;
import java.util.List;

public class ProductSelectionAdapter extends RecyclerView.Adapter<ProductSelectionAdapter.ProductViewHolder> {

    private final Context context;
    private final List<Product> productList;
    private final List<Product> selectedProducts = new ArrayList<>();

    public ProductSelectionAdapter(Context context, List<Product> productList) {
        this.context = context;
        this.productList = productList;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.list_item_product_selection, parent, false);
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

    public List<Product> getSelectedProducts() {
        return selectedProducts;
    }

    class ProductViewHolder extends RecyclerView.ViewHolder {
        private final CheckBox cbProduct;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            cbProduct = itemView.findViewById(R.id.cb_product_selection);
        }

        void bind(final Product product) {
            cbProduct.setText(product.getName());
            cbProduct.setChecked(selectedProducts.contains(product));

            cbProduct.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    if (!selectedProducts.contains(product)) {
                        selectedProducts.add(product);
                    }
                } else {
                    selectedProducts.remove(product);
                }
            });
        }
    }
}
