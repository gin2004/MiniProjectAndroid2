package com.example.miniproject2;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.miniproject2.adapters.CategoryAdapter;
import com.example.miniproject2.adapters.ProductAdapter;
import com.example.miniproject2.database.AppDatabase;
import com.example.miniproject2.database.entities.Category;
import com.example.miniproject2.database.entities.Order;
import com.example.miniproject2.database.entities.Product;
import com.example.miniproject2.database.entities.User;
import com.example.miniproject2.utils.UserSession;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private TextView tvWelcome;
    private Button btnLogin, btnLogout, btnAll, btnMyOrder;
    private RecyclerView rvCategories, rvProducts;
    private AppDatabase db;
    private UserSession session;
    private List<Category> categoriesList = new ArrayList<>();
    private List<Product> productsList = new ArrayList<>();
    private CategoryAdapter categoryAdapter;
    private ProductAdapter productAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = AppDatabase.getDatabase(this);
        session = new UserSession(this);

        tvWelcome = findViewById(R.id.tvWelcome);
        btnLogin = findViewById(R.id.btnLogin);
        btnLogout = findViewById(R.id.btnLogout);
        btnMyOrder = findViewById(R.id.btnMyOrder);
        btnAll = findViewById(R.id.btnAll);
        rvCategories = findViewById(R.id.rvCategories);
        rvProducts = findViewById(R.id.rvProducts);

        rvCategories.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        categoryAdapter = new CategoryAdapter(categoriesList, category -> {
            loadProductsByCategory(category.categoryId);
            btnAll.setAlpha(0.6f);
        });
        rvCategories.setAdapter(categoryAdapter);

        rvProducts.setLayoutManager(new LinearLayoutManager(this));
        productAdapter = new ProductAdapter(productsList, product -> {
            Intent intent = new Intent(MainActivity.this, ProductDetailActivity.class);
            intent.putExtra("productId", product.productId);
            startActivity(intent);
        });
        rvProducts.setAdapter(productAdapter);

        btnAll.setOnClickListener(v -> {
            categoryAdapter.clearSelection();
            loadAllProducts();
            btnAll.setAlpha(1.0f);
        });

        btnMyOrder.setOnClickListener(v -> {
            if (session.isLoggedIn()) {
                AppDatabase.databaseWriteExecutor.execute(() -> {
                    Order pendingOrder = db.orderDao().getPendingOrderByUser(session.getUserId());
                    runOnUiThread(() -> {
                        if (pendingOrder != null) {
                            Intent intent = new Intent(this, CheckoutActivity.class);
                            intent.putExtra("orderId", pendingOrder.orderId);
                            startActivity(intent);
                        } else {
                            Toast.makeText(this, "Your cart is empty", Toast.LENGTH_SHORT).show();
                        }
                    });
                });
            }
        });

        btnLogin.setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class)));
        btnLogout.setOnClickListener(v -> {
            session.logout();
            updateUI();
        });

        seedDatabase();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUI();
        loadCategories();
    }

    private void updateUI() {
        if (session.isLoggedIn()) {
            tvWelcome.setText("Hello, " + session.getUsername());
            btnLogin.setVisibility(View.GONE);
            btnLogout.setVisibility(View.VISIBLE);
            btnMyOrder.setVisibility(View.VISIBLE);
        } else {
            tvWelcome.setText("Welcome!");
            btnLogin.setVisibility(View.VISIBLE);
            btnLogout.setVisibility(View.GONE);
            btnMyOrder.setVisibility(View.GONE);
        }
    }

    private void loadCategories() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Category> categories = db.categoryDao().getAllCategories();
            runOnUiThread(() -> {
                categoriesList.clear();
                categoriesList.addAll(categories);
                categoryAdapter.notifyDataSetChanged();
            });
        });
    }

    private void loadAllProducts() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Product> products = db.productDao().getAllProducts();
            runOnUiThread(() -> {
                productsList.clear();
                productsList.addAll(products);
                productAdapter.notifyDataSetChanged();
            });
        });
    }

    private void loadProductsByCategory(int categoryId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            List<Product> products = db.productDao().getProductsByCategory(categoryId);
            runOnUiThread(() -> {
                productsList.clear();
                productsList.addAll(products);
                productAdapter.notifyDataSetChanged();
            });
        });
    }

    private void seedDatabase() {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            if (db.categoryDao().getCount() == 0) {
                db.categoryDao().insert(new Category("Electronics"));
                db.categoryDao().insert(new Category("Clothing"));
                db.categoryDao().insert(new Category("Books"));

                db.productDao().insert(new Product("Smartphone", 699.99, "Latest model smartphone", 1));
                db.productDao().insert(new Product("Laptop", 1200.00, "High performance laptop", 1));
                db.productDao().insert(new Product("T-Shirt", 19.99, "Cotton t-shirt", 2));
                db.productDao().insert(new Product("Jeans", 49.99, "Blue denim jeans", 2));
                db.productDao().insert(new Product("Android Guide", 29.99, "Learn Android development", 3));
            }
            if (db.userDao().getUserByUsername("admin") == null) {
                db.userDao().insert(new User("admin", "123", "System Admin"));
            }
            runOnUiThread(() -> {
                loadCategories();
                loadAllProducts();
                btnAll.setAlpha(1.0f);
            });
        });
    }
}
