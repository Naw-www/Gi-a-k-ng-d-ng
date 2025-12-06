package com.google.firebase.console.appshop;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.console.appshop.model.Product;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class FavouriteAdapter extends ArrayAdapter<Product> {

    private DatabaseReference mUserFavouritesDb;

    public FavouriteAdapter(@NonNull Context context, @NonNull List<Product> products) {
        super(context, 0, products);
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            mUserFavouritesDb = FirebaseDatabase.getInstance().getReference("Users")
                    .child(currentUser.getUid()).child("favourites");
        }
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        // Sử dụng layout item_product.xml để hiển thị chi tiết hơn
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_product, parent, false);
        }

        Product product = getItem(position);

        // Ánh xạ các view từ layout item_product.xml
        ImageView ivProductImage = convertView.findViewById(R.id.iv_product_image);
        TextView tvProductName = convertView.findViewById(R.id.tv_product_name);
        TextView tvProductPrice = convertView.findViewById(R.id.tv_product_price);
        TextView tvProductDescription = convertView.findViewById(R.id.tv_product_description);
        TextView tvProductRating = convertView.findViewById(R.id.tv_product_rating);
        ImageView ivFavorite = convertView.findViewById(R.id.iv_favorite);

        if (product != null) {
            // Điền thông tin sản phẩm vào các view
            tvProductName.setText(product.getName());
            tvProductDescription.setText(product.getDescription());

            NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            tvProductPrice.setText(formatter.format(product.getPrice()));

            double rating = product.getRating();
            tvProductRating.setText(String.format(Locale.US, "%.1f", rating > 0 ? rating : 4.5)); // Mặc định 4.5 nếu chưa có đánh giá

            Glide.with(getContext()).load(product.getImageUrl()).into(ivProductImage);

            // Đặt trái tim thành màu đỏ vì đây là màn hình yêu thích
            ivFavorite.setImageResource(R.drawable.ic_favorite_filled);
            ivFavorite.setColorFilter(Color.RED);

            // Bắt sự kiện nhấn vào trái tim để xóa khỏi danh sách yêu thích
            ivFavorite.setOnClickListener(v -> {
                if (mUserFavouritesDb != null && product.getId() != null) {
                    mUserFavouritesDb.child(product.getId()).removeValue()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(getContext(), "Đã xóa khỏi yêu thích", Toast.LENGTH_SHORT).show();
                                // Listener trong FavouriteActivity sẽ tự động cập nhật lại danh sách
                            });
                }
            });
        }

        return convertView;
    }
}