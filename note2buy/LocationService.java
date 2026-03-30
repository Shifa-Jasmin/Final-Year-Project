package com.example.note2buy;

import android.app.Service;
import android.content.Intent;
import android.location.Location;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;

import com.example.note2buy.database.AppDatabase;
import com.example.note2buy.database.Product;
import com.example.note2buy.database.Shop;
import com.example.note2buy.utils.Haversineutil;
import com.example.note2buy.utils.Notificationhelper;
import com.example.note2buy.utils.Placeshelper;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LocationService extends Service {

    private static final String TAG                    = "LocationService";
    private static final double GEOFENCE_RADIUS_METERS = 5000;
    private static final int    SHOP_REFRESH_INTERVAL  = 5;

    private final Map<String, Boolean> notifiedShops = new HashMap<>();
    private int locationUpdateCount = 0;

    private FusedLocationProviderClient fusedClient;
    private LocationCallback            locationCallback;
    private AppDatabase                 db;

    private double currentLat = 0, currentLon = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        db = AppDatabase.getInstance(this);
        Notificationhelper.createChannels(this);
        startForeground(1001, Notificationhelper.buildForegroundNotification(this));
        fusedClient = LocationServices.getFusedLocationProviderClient(this);
        startLocationUpdates();
    }

    private void startLocationUpdates() {
        LocationRequest request = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, 30_000L)
                .setMinUpdateIntervalMillis(15_000L)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult result) {
                Location location = result.getLastLocation();
                if (location == null) return;

                currentLat = location.getLatitude();
                currentLon = location.getLongitude();
                locationUpdateCount++;

                checkNearbyShopsFromDb();

                if (locationUpdateCount % SHOP_REFRESH_INTERVAL == 0)
                    refreshShopsFromPlaces();
            }
        };

        try {
            fusedClient.requestLocationUpdates(request, locationCallback,
                    Looper.getMainLooper());
        } catch (SecurityException e) {
            Log.e(TAG, "Permission error: " + e.getMessage());
        }
    }

    private void checkNearbyShopsFromDb() {
        List<Shop>    shops    = db.shopDao().getAllShops();
        List<Product> products = db.productDao().getAll();
        if (products.isEmpty()) return;

        for (Shop shop : shops) {
            boolean isNearby = Haversineutil.isWithinRadius(
                    currentLat, currentLon,
                    shop.latitude, shop.longitude,
                    GEOFENCE_RADIUS_METERS);

            if (isNearby && !Boolean.TRUE.equals(notifiedShops.get(shop.placeId))) {
                List<String> matchingItems = new ArrayList<>();
                for (Product p : products)
                    if (p.category.equalsIgnoreCase(shop.category))
                        matchingItems.add(p.name);

                if (!matchingItems.isEmpty()) {
                    double dist = Haversineutil.calculateDistance(
                            currentLat, currentLon, shop.latitude, shop.longitude);
                    Notificationhelper.sendShopAlert(
                            this, shop.name,
                            String.join(", ", matchingItems), dist,
                            shop.latitude, shop.longitude);
                    notifiedShops.put(shop.placeId, true);
                }
            }

            if (!isNearby) notifiedShops.remove(shop.placeId);
        }
    }

    private void refreshShopsFromPlaces() {
        List<String> categories = db.productDao().getDistinctCategories();
        if (categories.isEmpty()) return;

        String apiKey = getString(R.string.google_maps_key);

        Placeshelper.fetchNearbyShops(currentLat, currentLon, categories,
                apiKey, 20000,
                new Placeshelper.PlacesCallback() {
                    @Override
                    public void onSuccess(List<Shop> shops) {
                        db.shopDao().deleteAll();
                        db.shopDao().insertAll(shops);
                        checkNearbyShopsFromDb();
                    }

                    @Override
                    public void onFailure(String error) {
                        Log.e(TAG, "Places fetch failed: " + error);
                    }
                });
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (fusedClient != null && locationCallback != null)
            fusedClient.removeLocationUpdates(locationCallback);
    }

    @Nullable @Override public IBinder onBind(Intent intent) { return null; }
}