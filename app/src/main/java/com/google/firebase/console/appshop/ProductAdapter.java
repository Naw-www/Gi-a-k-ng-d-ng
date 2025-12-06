package com.google.firebase.console.appshop;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.console.appshop.model.Product;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private Context mContext;
    private List<Product> mProductList;
    private DatabaseReference mUserFavouritesDb;
    private Set<String> favouriteProductIds = new HashSet<>();

    public ProductAdapter(Context context, List<Product> productList) {
        mContext = context;
        mProductList = productList;
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            mUserFavouritesDb = FirebaseDatabase.getInstance().getReference("Users").child(currentUser.getUid()).child("favourites");
            fetchFavouriteIds();
        }
    }

    private void fetchFavouriteIds() {
        if (mUserFavouritesDb == null) return;
        mUserFavouritesDb.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                favouriteProductIds.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    favouriteProductIds.add(snapshot.getKey());
                }
                notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(mContext, "Lỗi tải danh sách yêu thích", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(mContext).inflate(R.layout.item_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = mProductList.get(position);
        if (product == null || product.getId() == null) {
            return;
        }

        holder.bind(product, favouriteProductIds.contains(product.getId()));

        holder.ivFavorite.setOnClickListener(v -> {
            if (mUserFavouritesDb != null) {
                if (favouriteProductIds.contains(product.getId())) {
                    mUserFavouritesDb.child(product.getId()).removeValue();
                    Toast.makeText(mContext, "Đã xóa khỏi yêu thích", Toast.LENGTH_SHORT).show();
                } else {
                    mUserFavouritesDb.child(product.getId()).setValue(true);
                    Toast.makeText(mContext, "Đã thêm vào yêu thích", Toast.LENGTH_SHORT).show();
                }
            }
        });

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(mContext, DetailActivity.class);
            intent.putExtra("productId", product.getId());
            mContext.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return mProductList.size();
    }

    public class ProductViewHolder extends RecyclerView.ViewHolder {
        ImageView ivProductImage, ivStar, ivFavorite;
        TextView tvProductName, tvProductPrice, tvOriginalPrice, tvProductDescription, tvProductRating;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            ivProductImage = itemView.findViewById(R.id.iv_product_image);
            ivStar = itemView.findViewById(R.id.iv_star);
            ivFavorite = itemView.findViewById(R.id.iv_favorite);
            tvProductName = itemView.findViewById(R.id.tv_product_name);
            tvProductPrice = itemView.findViewById(R.id.tv_product_price);
            tvOriginalPrice = itemView.findViewById(R.id.tv_original_price);
            tvProductDescription = itemView.findViewById(R.id.tv_product_description);
            tvProductRating = itemView.findViewById(R.id.tv_product_rating);
        }

        void bind(Product product, boolean isFavourite) {
            tvProductName.setText(product.getName());
            tvProductDescription.setText(product.getDescription());

            NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));

            if (product.getDiscountPercentage() > 0) {
                double originalPrice = product.getPrice();
                double discountedPrice = originalPrice * (100 - product.getDiscountPercentage()) / 100;

                tvProductPrice.setText(formatter.format(discountedPrice));
                tvOriginalPrice.setText(formatter.format(originalPrice));
                tvOriginalPrice.setPaintFlags(tvOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                tvOriginalPrice.setVisibility(View.VISIBLE);
            } else {
                tvProductPrice.setText(formatter.format(product.getPrice()));
                tvOriginalPrice.setVisibility(View.GONE);
            }

            double rating = product.getRating();
            tvProductRating.setText(String.format(Locale.US, "%.1f", rating > 0 ? rating : 4.5));

            Glide.with(mContext).load(product.getImageUrl()).into(ivProductImage);

            if (isFavourite) {
                ivFavorite.setImageResource(R.drawable.ic_favorite_filled);
                ivFavorite.setColorFilter(Color.RED);
            } else {
                ivFavorite.setImageResource(R.drawable.ic_favorite_border);
                ivFavorite.clearColorFilter();
            }
        }
    }
}
