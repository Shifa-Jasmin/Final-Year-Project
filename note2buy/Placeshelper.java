package com.example.note2buy.utils;

import android.util.Log;

import com.example.note2buy.database.Shop;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Placeshelper {

    private static final String TAG      = "PlacesHelper";
    private static final String OVERPASS = "https://overpass-api.de/api/interpreter";

    // Maps app category → OpenStreetMap shop tags
    private static final Map<String, String> CATEGORY_OSM_MAP = new HashMap<>();

    static {
        CATEGORY_OSM_MAP.put("Grocery",           "supermarket|convenience|grocery");
        CATEGORY_OSM_MAP.put("Fruits",             "supermarket|convenience|greengrocer");
        CATEGORY_OSM_MAP.put("Vegetables",         "supermarket|convenience|greengrocer");
        CATEGORY_OSM_MAP.put("Sweets",             "confectionery|sweets|chocolate");
        CATEGORY_OSM_MAP.put("Medicine",           "pharmacy|chemist|medical_supply");
        CATEGORY_OSM_MAP.put("Fashion",            "clothes|shoes|fashion|boutique");
        CATEGORY_OSM_MAP.put("Bakery & Fast Food", "bakery|fast_food|restaurant|pizza|cafe");
    }

    public interface PlacesCallback {
        void onSuccess(List<Shop> shops);
        void onFailure(String error);
    }

    public static void fetchNearbyShops(double latitude, double longitude,
                                        List<String> categories, String apiKey,
                                        int radiusMeters, PlacesCallback callback) {
        new Thread(() -> {
            List<Shop>   allShops  = new ArrayList<>();
            List<String> addedIds  = new ArrayList<>();

            for (String category : categories) {
                String osmTags = CATEGORY_OSM_MAP.get(category);
                if (osmTags == null) osmTags = "supermarket|convenience";

                String[] tags = osmTags.split("\\|");

                for (String tag : tags) {
                    try {
                        String query = "[out:json][timeout:25];"
                                + "("
                                + "node[\"shop\"=\"" + tag + "\"]"
                                + "(around:" + radiusMeters + ","
                                + latitude + "," + longitude + ");"
                                + "way[\"shop\"=\"" + tag + "\"]"
                                + "(around:" + radiusMeters + ","
                                + latitude + "," + longitude + ");"
                                + "node[\"amenity\"=\"" + tag + "\"]"
                                + "(around:" + radiusMeters + ","
                                + latitude + "," + longitude + ");"
                                + ");"
                                + "out center;";

                        URL url = new URL(OVERPASS);
                        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                        conn.setRequestMethod("POST");
                        conn.setDoOutput(true);
                        conn.setConnectTimeout(15000);
                        conn.setReadTimeout(15000);
                        conn.setRequestProperty("Content-Type",
                                "application/x-www-form-urlencoded");

                        OutputStream os = conn.getOutputStream();
                        os.write(("data=" + java.net.URLEncoder.encode(query, "UTF-8"))
                                .getBytes("UTF-8"));
                        os.flush();
                        os.close();

                        if (conn.getResponseCode() != 200) {
                            Log.e(TAG, "HTTP error: " + conn.getResponseCode());
                            continue;
                        }

                        BufferedReader reader = new BufferedReader(
                                new InputStreamReader(conn.getInputStream(), "UTF-8"));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) sb.append(line);
                        reader.close();

                        JSONObject json     = new JSONObject(sb.toString());
                        JSONArray  elements = json.getJSONArray("elements");

                        for (int i = 0; i < elements.length(); i++) {
                            JSONObject el = elements.getJSONObject(i);

                            double lat, lon;
                            if (el.getString("type").equals("node")) {
                                lat = el.getDouble("lat");
                                lon = el.getDouble("lon");
                            } else {
                                JSONObject center = el.optJSONObject("center");
                                if (center == null) continue;
                                lat = center.getDouble("lat");
                                lon = center.getDouble("lon");
                            }

                            JSONObject osmTags2 = el.optJSONObject("tags");
                            if (osmTags2 == null) continue;

                            String name = osmTags2.optString("name", "");
                            if (name.isEmpty()) continue;

                            String placeId = el.getString("type") + "_" + el.getLong("id");
                            if (addedIds.contains(placeId)) continue;
                            addedIds.add(placeId);

                            String address = buildAddress(osmTags2);

                            allShops.add(new Shop(
                                    name, category,
                                    lat, lon,
                                    address, placeId, 0f));
                        }

                    } catch (Exception e) {
                        Log.e(TAG, "Overpass error: " + e.getMessage());
                    }
                }
            }

            if (allShops.isEmpty()) callback.onFailure("No shops found nearby.");
            else                    callback.onSuccess(allShops);

        }).start();
    }

    private static String buildAddress(JSONObject tags) {
        StringBuilder sb     = new StringBuilder();
        String street        = tags.optString("addr:street", "");
        String city          = tags.optString("addr:city",   "");
        String suburb        = tags.optString("addr:suburb", "");

        if (!street.isEmpty()) sb.append(street);
        if (!suburb.isEmpty()) { if (sb.length() > 0) sb.append(", "); sb.append(suburb); }
        if (!city.isEmpty())   { if (sb.length() > 0) sb.append(", "); sb.append(city);   }

        return sb.length() > 0 ? sb.toString() : "Nearby";
    }
}