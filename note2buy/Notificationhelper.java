package com.example.note2buy.utils;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;

import androidx.core.app.NotificationCompat;

import com.example.note2buy.Nearbyshopsactivity;
import com.example.note2buy.NotificationReminderReceiver;
import com.example.note2buy.R;

public class Notificationhelper {

    public static final String CHANNEL_ID_LOCATION = "location_service_channel";
    public static final String CHANNEL_ID_SHOP     = "shop_alert_channel";
    private static int shopNotifId = 2000;

    // ── Create notification channels ──────────────────────────────────────────
    public static void createChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm =
                    context.getSystemService(NotificationManager.class);

            NotificationChannel locCh = new NotificationChannel(
                    CHANNEL_ID_LOCATION, "Location Tracking",
                    NotificationManager.IMPORTANCE_LOW);
            locCh.setDescription("Keeps GPS tracking active");
            nm.createNotificationChannel(locCh);

            NotificationChannel shopCh = new NotificationChannel(
                    CHANNEL_ID_SHOP, "Shop Alerts",
                    NotificationManager.IMPORTANCE_HIGH);
            shopCh.setDescription("Alerts when near a relevant shop");
            nm.createNotificationChannel(shopCh);
        }
    }

    // ── Foreground service notification ───────────────────────────────────────
    public static Notification buildForegroundNotification(Context context) {
        Intent intent = new Intent(context, Nearbyshopsactivity.class);
        PendingIntent pi = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(context, CHANNEL_ID_LOCATION)
                .setContentTitle("Note2Buy is active")
                .setContentText("Watching for nearby shops…")
                .setSmallIcon(R.drawable.ic_location)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    // ── Shop alert notification ───────────────────────────────────────────────
    public static void sendShopAlert(Context context, String shopName,
                                     String itemsSummary, double distanceKm,
                                     double shopLat, double shopLon) {

        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (nm == null) return;

        // ── Build Google Maps intent ──────────────────────────────────────────
        String mapUri = "geo:" + shopLat + "," + shopLon
                + "?q=" + shopLat + "," + shopLon
                + "(" + Uri.encode(shopName) + ")";

        Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(mapUri));
        mapIntent.setPackage("com.google.android.apps.maps");
        mapIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        // Fallback to browser if Maps not installed
        Intent finalIntent;
        if (mapIntent.resolveActivity(context.getPackageManager()) != null) {
            finalIntent = mapIntent;
        } else {
            String browserUri = "https://www.google.com/maps/search/?api=1&query="
                    + shopLat + "," + shopLon;
            finalIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(browserUri));
            finalIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }

        PendingIntent mapPi = PendingIntent.getActivity(
                context, shopNotifId, finalIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // ── Schedule 2 minute reminder ────────────────────────────────────────
        Intent reminderIntent = new Intent(context, NotificationReminderReceiver.class);
        reminderIntent.putExtra("shop_name", shopName);
        reminderIntent.putExtra("items_summary", itemsSummary);

        PendingIntent reminderPi = PendingIntent.getBroadcast(
                context, shopNotifId + 1000, reminderIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        AlarmManager am = (AlarmManager)
                context.getSystemService(Context.ALARM_SERVICE);

        if (am != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(
                            AlarmManager.ELAPSED_REALTIME_WAKEUP,
                            SystemClock.elapsedRealtime() + (2 * 60 * 1000),
                            reminderPi);
                }
            } else {
                am.setExactAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        SystemClock.elapsedRealtime() + (2 * 60 * 1000),
                        reminderPi);
            }
        }

        // ── Build and send notification ───────────────────────────────────────
        String distText = Haversineutil.formatDistance(distanceKm);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ID_SHOP)
                        .setContentTitle("Shop nearby: " + shopName)
                        .setContentText(itemsSummary + " • " + distText)
                        .setStyle(new NotificationCompat.BigTextStyle()
                                .bigText("You can buy: " + itemsSummary
                                        + "\n📍 " + distText
                                        + "\n⏰ Reminder set for 2 mins!"))
                        .setSmallIcon(R.drawable.ic_shop)
                        .setContentIntent(mapPi)
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_HIGH);

        nm.notify(shopNotifId++, builder.build());
    }
}