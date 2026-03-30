package com.example.note2buy.utils;

public class Haversineutil {

    private static final double EARTH_RADIUS_KM = 6371.0;

    public static double calculateDistance(
            double lat1, double lon1,
            double lat2, double lon2) {

        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    public static String formatDistance(double distanceKm) {
        if (distanceKm < 1.0) {
            return (int)(distanceKm * 1000) + " m away";
        }
        return String.format("%.1f km away", distanceKm);
    }

    public static boolean isWithinRadius(
            double userLat, double userLon,
            double shopLat, double shopLon,
            double radiusMeters) {
        return calculateDistance(userLat, userLon, shopLat, shopLon) * 1000 <= radiusMeters;
    }
}