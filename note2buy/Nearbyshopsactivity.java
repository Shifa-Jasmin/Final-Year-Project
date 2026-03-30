package com.example.note2buy;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.note2buy.adapter.ShopAdapter;
import com.example.note2buy.database.AppDatabase;
import com.example.note2buy.database.Shop;
import com.example.note2buy.utils.Haversineutil;
import com.example.note2buy.utils.Placeshelper;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import android.content.Intent;
public class Nearbyshopsactivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap                gMap;
    private RecyclerView             recyclerShops;
    private ProgressBar              progressBar;
    private TextView                 tvStatus;
    private FusedLocationProviderClient fusedClient;
    private AppDatabase              db;

    private double userLat = 0, userLon = 0;
    private final List<Shop> shopList = new ArrayList<>();
    private ShopAdapter shopAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nearby_shops);

        recyclerShops = findViewById(R.id.recyclerShops);
        progressBar   = findViewById(R.id.progressBar);
        tvStatus      = findViewById(R.id.tvStatus);

        db          = AppDatabase.getInstance(this);
        fusedClient = LocationServices.getFusedLocationProviderClient(this);

        recyclerShops.setLayoutManager(new LinearLayoutManager(this));
        shopAdapter = new ShopAdapter(this, shopList);
        recyclerShops.setAdapter(shopAdapter);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Nearby Shops");
        }

        SupportMapFragment mapFragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapFragment);
        if (mapFragment != null) mapFragment.getMapAsync(this);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        gMap = googleMap;

        // Check if opened from notification
        Intent intent = getIntent();
        boolean autoZoom = intent.getBooleanExtra("auto_zoom", false);

        if (autoZoom) {
            double shopLat  = intent.getDoubleExtra("shop_lat", 0);
            double shopLon  = intent.getDoubleExtra("shop_lon", 0);
            String shopName = intent.getStringExtra("shop_name");

            // Enable my location
            if (ActivityCompat.checkSelfPermission(this,
                    Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED) {
                gMap.setMyLocationEnabled(true);
            }

            // Zoom directly to shop location
            LatLng shopLatLng = new LatLng(shopLat, shopLon);
            gMap.moveCamera(CameraUpdateFactory.newLatLngZoom(shopLatLng, 16f));

            // Add shop marker
            gMap.addMarker(new MarkerOptions()
                    .position(shopLatLng)
                    .title(shopName)
                    .snippet("Shop is here!")
                    .icon(BitmapDescriptorFactory.defaultMarker(
                            BitmapDescriptorFactory.HUE_RED)));

            // Show status
            tvStatus.setText("Showing: " + shopName);
            progressBar.setVisibility(View.GONE);

        } else {
            // Normal flow — load all nearby shops
            loadUserLocationAndShops();
        }
    }

    private void loadUserLocationAndShops() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show();
            return;
        }

        gMap.setMyLocationEnabled(true);
        showLoading("Getting your location…");

        fusedClient.getLastLocation().addOnSuccessListener(location -> {
            if (location == null) {
                tvStatus.setText("Could not get location. Try again.");
                progressBar.setVisibility(View.GONE);
                return;
            }
            userLat = location.getLatitude();
            userLon = location.getLongitude();

            gMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(userLat, userLon), 14f));
            fetchShops();
        });
    }

    private void fetchShops() {
        showLoading("Finding nearby shops…");
        List<String> categories = db.productDao().getDistinctCategories();

        if (categories.isEmpty()) {
            tvStatus.setText("Add products to your list first.");
            progressBar.setVisibility(View.GONE);
            return;
        }

        String apiKey = getString(R.string.google_maps_key);

        Placeshelper.fetchNearbyShops(userLat, userLon, categories, apiKey, 20000,
                new Placeshelper.PlacesCallback() {
                    @Override
                    public void onSuccess(List<Shop> shops) {
                        db.shopDao().deleteAll();
                        db.shopDao().insertAll(shops);

                        Collections.sort(shops, (a, b) -> Double.compare(
                                Haversineutil.calculateDistance(userLat, userLon, a.latitude, a.longitude),
                                Haversineutil.calculateDistance(userLat, userLon, b.latitude, b.longitude)));

                        runOnUiThread(() -> {
                            shopList.clear();
                            shopList.addAll(shops);
                            shopAdapter.setUserLocation(userLat, userLon);
                            shopAdapter.notifyDataSetChanged();
                            plotShopsOnMap(shops);
                            progressBar.setVisibility(View.GONE);
                            tvStatus.setText(shops.size() + " shops found nearby");
                        });
                    }

                    @Override
                    public void onFailure(String error) {
                        runOnUiThread(() -> {
                            progressBar.setVisibility(View.GONE);
                            tvStatus.setText("Could not fetch shops. Check internet.");
                            Toast.makeText(Nearbyshopsactivity.this,
                                    error, Toast.LENGTH_LONG).show();
                        });
                    }
                });
    }

    private void plotShopsOnMap(List<Shop> shops) {
        gMap.clear();
        gMap.addMarker(new MarkerOptions()
                .position(new LatLng(userLat, userLon))
                .title("You are here")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));

        for (Shop shop : shops) {
            double dist = Haversineutil.calculateDistance(
                    userLat, userLon, shop.latitude, shop.longitude);
            gMap.addMarker(new MarkerOptions()
                    .position(new LatLng(shop.latitude, shop.longitude))
                    .title(shop.name)
                    .snippet(Haversineutil.formatDistance(dist) + " • " + shop.category)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
        }
    }

    private void showLoading(String message) {
        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setText(message);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}