package com.google.firebase.console.appshop;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.google.firebase.console.appshop.model.Product;

import java.util.List;

public class GridAdapter extends ArrayAdapter<Product> {

    public GridAdapter(@NonNull Context context, @NonNull List<Product> products) {
        super(context, 0, products);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.grid_item, parent, false);
        }

        Product product = getItem(position);

        ImageView ivProductImage = convertView.findViewById(R.id.iv_product_image);
        TextView tvProductName = convertView.findViewById(R.id.tv_product_name);
        TextView tvProductPrice = convertView.findViewById(R.id.tv_product_price);

        if (product != null) {
            tvProductName.setText(product.getName());
            tvProductPrice.setText(String.format("$%.2f", product.getPrice()));

            // Use Glide to load the image from the URL
            Glide.with(getContext())
                    .load(product.getImageUrl())
                    .placeholder(R.mipmap.ic_launcher) // Image while loading
                    .error(android.R.drawable.ic_dialog_alert)   // Image on error
                    .into(ivProductImage);
        }

        return convertView;
    }
}
