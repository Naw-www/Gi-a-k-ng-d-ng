package com.google.firebase.console.appshop;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.console.appshop.model.Voucher;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class VoucherListActivity extends AppCompatActivity {

    private RecyclerView rvVoucherList;
    private VoucherListAdapter adapter;
    private List<Voucher> voucherList;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voucher_list);

        Toolbar toolbar = findViewById(R.id.toolbar_voucher_list);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        rvVoucherList = findViewById(R.id.rv_voucher_list);
        rvVoucherList.setLayoutManager(new LinearLayoutManager(this));
        voucherList = new ArrayList<>();
        adapter = new VoucherListAdapter(this, voucherList);
        rvVoucherList.setAdapter(adapter);

        mDatabase = FirebaseDatabase.getInstance().getReference("Vouchers");

        loadVouchers();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadVouchers() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                voucherList.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Voucher voucher = snapshot.getValue(Voucher.class);
                    if (voucher != null) {
                        voucherList.add(voucher);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(VoucherListActivity.this, "Failed to load vouchers.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
