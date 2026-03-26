package com.example.miniproject2;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.miniproject2.database.AppDatabase;
import com.example.miniproject2.database.entities.Order;
import com.example.miniproject2.database.entities.OrderDetail;
import com.example.miniproject2.database.entities.Product;

import java.util.ArrayList;
import java.util.List;

public class CheckoutActivity extends AppCompatActivity {
    private RecyclerView rvCheckoutItems;
    private TextView tvTotal;
    private Button btnPay;
    private AppDatabase db;
    private int orderId;
    private List<CheckoutItem> checkoutItems = new ArrayList<>();
    private CheckoutAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        db = AppDatabase.getDatabase(this);
        orderId = getIntent().getIntExtra("orderId", -1);

        rvCheckoutItems = findViewById(R.id.rvCheckoutItems);
        tvTotal = findViewById(R.id.tvTotal);
        btnPay = findViewById(R.id.btnPay);

        rvCheckoutItems.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CheckoutAdapter(checkoutItems);
        rvCheckoutItems.setAdapter(adapter);

        loadOrderData();

        btnPay.setOnClickListener(v -> {
            AppDatabase.databaseWriteExecutor.execute(() -> {
                Order order = db.orderDao().getOrderById(orderId);
                if (order != null) {
                    order.status = "Paid";
                    db.orderDao().update(order);
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Payment Successful!", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(this, InvoiceActivity.class);
                        intent.putExtra("orderId", orderId);
                        startActivity(intent);
                        finish();
                    });
                }
            });
        });
    }

    private void loadOrderData() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<OrderDetail> details = db.orderDetailDao().getOrderDetailsByOrderId(orderId);
            double total = 0;
            checkoutItems.clear();
            for (OrderDetail detail : details) {
                Product product = db.productDao().getProductById(detail.productId);
                if (product != null) {
                    double subtotal = product.price * detail.quantity;
                    checkoutItems.add(new CheckoutItem(product.productName, product.price, detail.quantity, subtotal));
                    total += subtotal;
                }
            }
            final double finalTotal = total;
            runOnUiThread(() -> {
                adapter.notifyDataSetChanged();
                tvTotal.setText(String.format("$%.2f", finalTotal));
            });
        });
    }

    private static class CheckoutItem {
        String name;
        double price;
        int quantity;
        double subtotal;

        CheckoutItem(String name, double price, int quantity, double subtotal) {
            this.name = name;
            this.price = price;
            this.quantity = quantity;
            this.subtotal = subtotal;
        }
    }

    private static class CheckoutAdapter extends RecyclerView.Adapter<CheckoutAdapter.ViewHolder> {
        private List<CheckoutItem> items;

        CheckoutAdapter(List<CheckoutItem> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_checkout, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            CheckoutItem item = items.get(position);
            holder.tvName.setText(item.name);
            holder.tvPrice.setText(String.format("$%.2f each", item.price));
            holder.tvQuantity.setText("x" + item.quantity);
            holder.tvSubtotal.setText(String.format("$%.2f", item.subtotal));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvPrice, tvQuantity, tvSubtotal;
            ViewHolder(View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvCheckoutProductName);
                tvPrice = itemView.findViewById(R.id.tvCheckoutProductPrice);
                tvQuantity = itemView.findViewById(R.id.tvCheckoutQuantity);
                tvSubtotal = itemView.findViewById(R.id.tvCheckoutSubtotal);
            }
        }
    }
}
