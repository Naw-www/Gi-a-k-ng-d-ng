package com.google.firebase.console.appshop;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.console.appshop.model.CartItem;
import com.google.firebase.database.FirebaseDatabase;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {

    private final Context context;
    private final List<CartItem> cartItemList;
    private final List<CartItem> selectedItems = new ArrayList<>();

    public interface OnCartAction_Listener {
        void onTotalPriceChanged(double newTotal);
        void onItemSelectionChanged(List<CartItem> selectedItems);
    }

    private OnCartAction_Listener listener;

    public CartAdapter(Context context, List<CartItem> cartItems, OnCartAction_Listener listener) {
        this.context = context;
        this.cartItemList = cartItems;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.cart_item, parent, false);
        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
        CartItem cartItem = cartItemList.get(position);
        if (cartItem == null) return;

        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));

        holder.tvCartItemName.setText(cartItem.getName());
        holder.tvCartItemPrice.setText(currencyFormat.format(cartItem.getPrice()));
        holder.tvCartItemQuantity.setText(String.valueOf(cartItem.getQuantity()));

        Glide.with(context)
             .load(cartItem.getImageUrl())
             .placeholder(R.mipmap.ic_launcher)
             .into(holder.ivCartItemImage);

        holder.cbSelectItem.setOnCheckedChangeListener(null); // prevent listener from firing on bind
        holder.cbSelectItem.setChecked(selectedItems.contains(cartItem));

        holder.cbSelectItem.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                if (!selectedItems.contains(cartItem)) {
                    selectedItems.add(cartItem);
                }
            } else {
                selectedItems.remove(cartItem);
            }
            if (listener != null) {
                 listener.onItemSelectionChanged(selectedItems);
            }
        });

        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        holder.btnIncrease.setOnClickListener(v -> {
            int newQuantity = cartItem.getQuantity() + 1;
            updateQuantityInFirebase(userId, cartItem, newQuantity);
        });

        holder.btnDecrease.setOnClickListener(v -> {
            if (cartItem.getQuantity() > 1) {
                int newQuantity = cartItem.getQuantity() - 1;
                updateQuantityInFirebase(userId, cartItem, newQuantity);
            } else {
                removeCartItem(userId, cartItem.getId());
            }
        });

        holder.btnRemove.setOnClickListener(v -> removeCartItem(userId, cartItem.getId()));
    }

    @Override
    public int getItemCount() {
        return cartItemList.size();
    }

    private void updateQuantityInFirebase(String userId, CartItem item, int newQuantity) {
        FirebaseDatabase.getInstance().getReference("Carts").child(userId).child(item.getId()).child("quantity").setValue(newQuantity);
    }

    private void removeCartItem(String userId, String itemId) {
        FirebaseDatabase.getInstance().getReference("Carts").child(userId).child(itemId).removeValue()
                .addOnSuccessListener(aVoid -> Toast.makeText(context, "Item removed", Toast.LENGTH_SHORT).show());
    }
    
    public void selectAll(boolean isSelected) {
        selectedItems.clear();
        if (isSelected) {
            selectedItems.addAll(cartItemList);
        }
        notifyDataSetChanged();
        if(listener != null) {
            listener.onItemSelectionChanged(selectedItems);
        }
    }

    public List<CartItem> getSelectedItems() {
        return selectedItems;
    }

    public void updateSelectedItems() {
        ListIterator<CartItem> iterator = selectedItems.listIterator();
        while (iterator.hasNext()) {
            CartItem selected = iterator.next();
            int index = cartItemList.indexOf(selected);
            if (index != -1) {
                iterator.set(cartItemList.get(index));
            } else {
                iterator.remove();
            }
        }
    }

    public static class CartViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbSelectItem;
        ImageView ivCartItemImage;
        TextView tvCartItemName, tvCartItemPrice, tvCartItemQuantity;
        ImageButton btnIncrease, btnDecrease, btnRemove;

        public CartViewHolder(@NonNull View itemView) {
            super(itemView);
            cbSelectItem = itemView.findViewById(R.id.cb_select_item);
            ivCartItemImage = itemView.findViewById(R.id.iv_cart_item_image);
            tvCartItemName = itemView.findViewById(R.id.tv_cart_item_name);
            tvCartItemPrice = itemView.findViewById(R.id.tv_cart_item_price);
            tvCartItemQuantity = itemView.findViewById(R.id.tv_cart_item_quantity);
            btnIncrease = itemView.findViewById(R.id.btn_cart_increase);
            btnDecrease = itemView.findViewById(R.id.btn_cart_decrease);
            btnRemove = itemView.findViewById(R.id.btn_remove_from_cart);
        }
    }
}
