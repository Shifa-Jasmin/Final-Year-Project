package com.example.note2buy;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.app.NotificationManager;

import androidx.core.app.NotificationCompat;

import com.example.note2buy.database.AppDatabase;
import com.example.note2buy.database.Product;
import com.example.note2buy.utils.Notificationhelper;

import java.util.List;

public class NotificationReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String shopName = intent.getStringExtra("shop_name");

        AppDatabase   db       = AppDatabase.getInstance(context);
        List<Product> products = db.productDao().getAll();

        if (products.isEmpty()) return;

        StringBuilder remaining = new StringBuilder();
        for (Product p : products) {
            remaining.append("• ").append(p.name).append("\n");
        }

        Notificationhelper.createChannels(context);

        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (nm == null) return;

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context,
                        Notificationhelper.CHANNEL_ID_SHOP)
                        .setContentTitle("Did you buy everything at " + shopName + "?")
                        .setContentText("You still have items pending!")
                        .setStyle(new NotificationCompat.BigTextStyle()
                                .bigText("Still pending:\n"
                                        + remaining.toString().trim()))
                        .setSmallIcon(R.drawable.ic_shop)
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_HIGH);

        nm.notify(5001, builder.build());
    }
}