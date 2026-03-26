package com.example.miniproject2;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.miniproject2.database.AppDatabase;
import com.example.miniproject2.database.entities.Order;
import com.example.miniproject2.database.entities.OrderDetail;
import com.example.miniproject2.database.entities.Product;
import com.example.miniproject2.utils.UserSession;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ProductDetailActivity extends AppCompatActivity {
    private TextView tvName, tvPrice, tvDescription;
    private Button btnAddToCart;
    private AppDatabase db;
    private UserSession session;
    private int productId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        db = AppDatabase.getDatabase(this);
        session = new UserSession(this);

        tvName = findViewById(R.id.tvDetailName);
        tvPrice = findViewById(R.id.tvDetailPrice);
        tvDescription = findViewById(R.id.tvDetailDescription);
        btnAddToCart = findViewById(R.id.btnAddToCart);

        productId = getIntent().getIntExtra("productId", -1);

        loadProductDetails();

        btnAddToCart.setOnClickListener(v -> {
            if (!session.isLoggedIn()) {
                Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, LoginActivity.class));
            } else {
                addToCart();
            }
        });
    }

    private void loadProductDetails() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            Product product = db.productDao().getProductById(productId);
            if (product != null) {
                runOnUiThread(() -> {
                    tvName.setText(product.productName);
                    tvPrice.setText(String.format("$%.2f", product.price));
                    tvDescription.setText(product.description);
                });
            }
        });
    }

    private void addToCart() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            int userId = session.getUserId();
            Order pendingOrder = db.orderDao().getPendingOrderByUser(userId);
            int orderId;
            if (pendingOrder == null) {
                String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
                Order newOrder = new Order(userId, currentDate, "Pending");
                orderId = (int) db.orderDao().insert(newOrder);
            } else {
                orderId = pendingOrder.orderId;
            }

            OrderDetail existingDetail = db.orderDetailDao().getDetailByOrderAndProduct(orderId, productId);
            if (existingDetail != null) {
                existingDetail.quantity += 1;
                db.orderDetailDao().update(existingDetail);
            } else {
                OrderDetail detail = new OrderDetail(orderId, productId, 1);
                db.orderDetailDao().insert(detail);
            }

            runOnUiThread(() -> {
                Toast.makeText(this, "Added to cart!", Toast.LENGTH_SHORT).show();
                showCheckoutOption(orderId);
            });
        });
    }

    private void showCheckoutOption(int orderId) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Item Added")
                .setMessage("Do you want to continue shopping?")
                .setPositiveButton("Yes", (dialog, which) -> finish())
                .setNegativeButton("No (Checkout)", (dialog, which) -> {
                    Intent intent = new Intent(this, CheckoutActivity.class);
                    intent.putExtra("orderId", orderId);
                    startActivity(intent);
                    finish();
                })
                .show();
    }
}
