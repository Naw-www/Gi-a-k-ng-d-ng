package com.google.firebase.console.appshop;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.console.appshop.model.Voucher;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VoucherListAdapter extends RecyclerView.Adapter<VoucherListAdapter.VoucherViewHolder> {

    private final Context context;
    private final List<Voucher> voucherList;

    public VoucherListAdapter(Context context, List<Voucher> voucherList) {
        this.context = context;
        this.voucherList = voucherList;
    }

    @NonNull
    @Override
    public VoucherViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.list_item_voucher, parent, false);
        return new VoucherViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VoucherViewHolder holder, int position) {
        Voucher voucher = voucherList.get(position);
        holder.bind(voucher);
    }

    @Override
    public int getItemCount() {
        return voucherList.size();
    }

    class VoucherViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvVoucherTitle, tvVoucherDiscount;
        private final Button btnEdit, btnDelete;

        public VoucherViewHolder(@NonNull View itemView) {
            super(itemView);
            tvVoucherTitle = itemView.findViewById(R.id.tv_voucher_title);
            tvVoucherDiscount = itemView.findViewById(R.id.tv_voucher_discount);
            btnEdit = itemView.findViewById(R.id.btn_edit_voucher);
            btnDelete = itemView.findViewById(R.id.btn_delete_voucher);
        }

        void bind(final Voucher voucher) {
            tvVoucherTitle.setText(voucher.getTitle());
            tvVoucherDiscount.setText("Giảm giá: " + voucher.getDiscountPercentage() + "%");

            btnEdit.setOnClickListener(v -> {
                Intent intent = new Intent(context, EditVoucherActivity.class);
                intent.putExtra("voucherId", voucher.getId());
                context.startActivity(intent);
            });

            btnDelete.setOnClickListener(v -> showDeleteConfirmationDialog(voucher));
        }

        private void showDeleteConfirmationDialog(Voucher voucher) {
            new AlertDialog.Builder(context)
                    .setTitle("Xác nhận xóa")
                    .setMessage("Bạn có chắc chắn muốn xóa voucher này không? Thao tác này cũng sẽ gỡ bỏ giảm giá khỏi các sản phẩm liên quan.")
                    .setPositiveButton("Xóa", (dialog, which) -> deleteVoucher(voucher))
                    .setNegativeButton("Hủy", null)
                    .show();
        }

        private void deleteVoucher(Voucher voucher) {
            DatabaseReference vouchersRef = FirebaseDatabase.getInstance().getReference("Vouchers");
            DatabaseReference productsRef = FirebaseDatabase.getInstance().getReference("Products");

            List<Task<Void>> tasks = new ArrayList<>();

            // Task to remove the voucher
            tasks.add(vouchersRef.child(voucher.getId()).removeValue());

            // Tasks to remove discount from each product
            if (voucher.getProductIds() != null) {
                for (String productId : voucher.getProductIds()) {
                    Map<String, Object> productUpdate = new HashMap<>();
                    productUpdate.put("discountPercentage", 0);
                    tasks.add(productsRef.child(productId).updateChildren(productUpdate));
                }
            }

            Tasks.whenAll(tasks).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(context, "Xóa voucher thành công!", Toast.LENGTH_SHORT).show();
                    // The list will be updated by the ValueEventListener in the Activity
                } else {
                    Toast.makeText(context, "Đã có lỗi xảy ra.", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
}
