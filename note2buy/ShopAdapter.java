package com.example.note2buy.adapter;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.note2buy.HomeActivity;
import com.example.note2buy.Nearbyshopsactivity;
import com.example.note2buy.R;
import com.example.note2buy.database.AppDatabase;
import com.example.note2buy.database.Product;
import com.example.note2buy.database.Shop;
import com.example.note2buy.utils.Haversineutil;
import com.example.note2buy.utils.Notificationhelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

public class ShopAdapter extends RecyclerView.Adapter<ShopAdapter.ViewHolder> {

    private final Context    context;
    private final List<Shop> shopList;
    private double userLat = 0, userLon = 0;

    public ShopAdapter(Context context, List<Shop> shopList) {
        this.context  = context;
        this.shopList = shopList;
    }

    public void setUserLocation(double lat, double lon) {
        this.userLat = lat;
        this.userLon = lon;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_shop, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Shop shop = shopList.get(position);

        double dist = Haversineutil.calculateDistance(
                userLat, userLon, shop.latitude, shop.longitude);

        holder.tvShopName.setText(shop.name);
        holder.tvCategory.setText(shop.category);
        holder.tvAddress.setText(shop.address);
        holder.tvDistance.setText(Haversineutil.formatDistance(dist));

        if (shop.rating > 0) {
            holder.tvRating.setText(String.format("★ %.1f", shop.rating));
            holder.tvRating.setVisibility(View.VISIBLE);
        } else {
            holder.tvRating.setVisibility(View.GONE);
        }

        // ── Highlight nearest shop ────────────────────────────────────────────
        if (position == 0) {
            holder.cardView.setCardBackgroundColor(Color.parseColor("#FFF8E1"));
            holder.cardView.setStrokeColor(Color.parseColor("#FFC107"));
            holder.cardView.setStrokeWidth(6);
            holder.tvNearestBadge.setVisibility(View.VISIBLE);
        } else {
            holder.cardView.setCardBackgroundColor(Color.WHITE);
            holder.cardView.setStrokeColor(Color.parseColor("#E0E0E0"));
            holder.cardView.setStrokeWidth(1);
            holder.tvNearestBadge.setVisibility(View.GONE);
        }

        // ── Tap Directions button → open Maps + set 15 min reminder ──────────
        holder.btnDirections.setOnClickListener(v -> {
            openMaps(shop);
            schedule15MinReminder(context, shop.name);
            Toast.makeText(context,
                    "Reminder set for 2 mins — " + shop.name,
                    Toast.LENGTH_SHORT).show();
        });
    }

    // ── Open Google Maps ──────────────────────────────────────────────────────
    private void openMaps(Shop shop) {
        String uri = "google.navigation:q=" + shop.latitude + "," + shop.longitude
                + "&label=" + Uri.encode(shop.name);
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
        intent.setPackage("com.google.android.apps.maps");
        if (intent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(intent);
        } else {
            String browserUri = "https://www.google.com/maps/search/?api=1&query="
                    + shop.latitude + "," + shop.longitude;
            context.startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse(browserUri)));
        }
    }

    // ── Schedule 15 min reminder ──────────────────────────────────────────────
    private void schedule15MinReminder(Context context, String shopName) {
        AlarmManager am = (AlarmManager)
                context.getSystemService(Context.ALARM_SERVICE);

        if (am == null) return;

        // ← ADD THIS CHECK for Android 12+
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            if (!am.canScheduleExactAlarms()) {
                Intent intent = new Intent(
                        android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                return;
            }
        }

        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra("shop_name", shopName);

        PendingIntent pi = PendingIntent.getBroadcast(
                context, 3001, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        long triggerTime = SystemClock.elapsedRealtime() + (2 * 60 * 1000);

        am.setExactAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerTime, pi);
    }

    // ── BroadcastReceiver — fires after 15 mins ───────────────────────────────
    public static class ReminderReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            String shopName = intent.getStringExtra("shop_name");

            AppDatabase   db       = AppDatabase.getInstance(context);
            List<Product> products = db.productDao().getAll();

            // If all items bought already, no need to remind
            if (products.isEmpty()) return;

            // Build remaining items list
            StringBuilder remaining = new StringBuilder();
            for (Product p : products) {
                remaining.append("• ").append(p.name).append("\n");
            }

            Notificationhelper.createChannels(context);

            NotificationManager nm = (NotificationManager)
                    context.getSystemService(Context.NOTIFICATION_SERVICE);

            Intent tapIntent = new Intent(context, HomeActivity.class);
            PendingIntent tapPi = PendingIntent.getActivity(
                    context, 0, tapIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            NotificationCompat.Builder builder =
                    new NotificationCompat.Builder(context,
                            Notificationhelper.CHANNEL_ID_SHOP)
                            .setContentTitle("🛒 Did you buy everything "
                                    )
                            .setContentText("You still have items in your list!")
                            .setStyle(new NotificationCompat.BigTextStyle()
                                    .bigText("Still pending:\n"
                                            + remaining.toString().trim()))
                            .setSmallIcon(R.drawable.ic_shop)
                            .setContentIntent(tapPi)
                            .setAutoCancel(true)
                            .setPriority(NotificationCompat.PRIORITY_HIGH);

            nm.notify(4001, builder.build());
        }
    }

    @Override
    public int getItemCount() { return shopList.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        TextView         tvShopName, tvCategory, tvAddress,
                tvDistance, tvRating, tvNearestBadge;
        MaterialButton   btnDirections;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView       = itemView.findViewById(R.id.shopCard);
            tvShopName     = itemView.findViewById(R.id.tvShopName);
            tvCategory     = itemView.findViewById(R.id.tvCategory);
            tvAddress      = itemView.findViewById(R.id.tvAddress);
            tvDistance     = itemView.findViewById(R.id.tvDistance);
            tvRating       = itemView.findViewById(R.id.tvRating);
            tvNearestBadge = itemView.findViewById(R.id.tvNearestBadge);
            btnDirections  = itemView.findViewById(R.id.btnDirections);
        }
    }
}