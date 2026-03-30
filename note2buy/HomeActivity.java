package com.example.note2buy;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.note2buy.adapter.ProductAdapter;
import com.example.note2buy.database.AppDatabase;
import com.example.note2buy.database.Product;
import com.example.note2buy.utils.Productcategorydetector;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;

public class HomeActivity extends AppCompatActivity {

    private EditText       etProduct;
    private TextView       tvDetectedCategory;
    private MaterialButton btnAddProduct;
    private MaterialButton btnFindShops;
    private RecyclerView   recyclerView;

    private ArrayList<Product> productList;
    private ProductAdapter     adapter;
    private AppDatabase        db;

    private static final int LOCATION_PERMISSION_CODE = 101;

    // Stores last detected category from API
    private String detectedCategory = "UNKNOWN";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        etProduct          = findViewById(R.id.etProduct);
        tvDetectedCategory = findViewById(R.id.tvDetectedCategory);
        btnAddProduct      = findViewById(R.id.btnAddProduct);
        btnFindShops       = findViewById(R.id.btnFindShops);
        recyclerView       = findViewById(R.id.recyclerViewProducts);

        db = AppDatabase.getInstance(this);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        productList = new ArrayList<>();
        adapter     = new ProductAdapter(this, productList);
        recyclerView.setAdapter(adapter);

        loadProducts();

        // ── Live category preview while typing ────────────────────────────────
        etProduct.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void afterTextChanged(Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String input = s.toString().trim();
                if (input.isEmpty()) {
                    tvDetectedCategory.setText("");
                    detectedCategory = "UNKNOWN";
                    return;
                }

                // Show loading while API fetches
                tvDetectedCategory.setText("Detecting...");
                tvDetectedCategory.setTextColor(
                        getResources().getColor(android.R.color.darker_gray));

                // Call Open Food Facts API asynchronously
                Productcategorydetector.detectCategory(input, category -> {
                    detectedCategory = category;
                    runOnUiThread(() -> {
                        if (category.equals("UNKNOWN")) {
                            tvDetectedCategory.setText("Not a valid shopping item");
                            tvDetectedCategory.setTextColor(
                                    getResources().getColor(android.R.color.holo_red_dark));
                        } else {
                            tvDetectedCategory.setText("Category: " + category);
                            tvDetectedCategory.setTextColor(
                                    getResources().getColor(android.R.color.holo_blue_dark));
                        }
                    });
                });
            }
        });

        // ── Add product ───────────────────────────────────────────────────────
        btnAddProduct.setOnClickListener(v -> {
            String name = etProduct.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(this, "Enter a product name", Toast.LENGTH_SHORT).show();
                return;
            }

            if (detectedCategory.equals("UNKNOWN")) {
                Toast.makeText(this,
                        "\"" + name + "\" is not a valid shopping item!",
                        Toast.LENGTH_LONG).show();
                return;
            }

            // Check if product already exists in list
            List<Product> existing = db.productDao().getAll();
            for (Product p : existing) {
                if (p.name.equalsIgnoreCase(name)) {
                    Toast.makeText(this,
                            "\"" + name + "\" is already in your list!",
                            Toast.LENGTH_SHORT).show();
                    etProduct.setText("");
                    tvDetectedCategory.setText("");
                    detectedCategory = "UNKNOWN";
                    return;
                }
            }

            // Add product
            String dateTime = new java.text.SimpleDateFormat(
                    "dd MMM yyyy  hh:mm a",
                    java.util.Locale.getDefault())
                    .format(new java.util.Date());

            db.productDao().insert(new Product(name, detectedCategory, dateTime));
            Toast.makeText(this,
                    "\"" + name + "\" added → " + detectedCategory,
                    Toast.LENGTH_SHORT).show();

            loadProducts();
            etProduct.setText("");
            tvDetectedCategory.setText("");
            detectedCategory = "UNKNOWN";
        });

        // ── Find nearby shops ─────────────────────────────────────────────────
        btnFindShops.setOnClickListener(v ->
                startActivity(new Intent(this, Nearbyshopsactivity.class)));

        checkLocationPermission();
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_CODE);
        } else {
            startLocationService();
        }
    }

    private void startLocationService() {
        Intent intent = new Intent(this, LocationService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            startForegroundService(intent);
        else
            startService(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_CODE
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationService();
        }
    }

    private void loadProducts() {
        productList.clear();
        productList.addAll(db.productDao().getAll());
        adapter.notifyDataSetChanged();
    }
}