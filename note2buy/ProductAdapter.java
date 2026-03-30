package com.example.note2buy.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.note2buy.R;
import com.example.note2buy.database.AppDatabase;
import com.example.note2buy.database.Product;

import java.util.ArrayList;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    private final Context context;
    private final ArrayList<Product> productList;
    private final AppDatabase db;

    // ✅ Constructor
    public ProductAdapter(Context context, ArrayList<Product> productList) {
        this.context     = context;
        this.productList = productList;
        this.db          = AppDatabase.getInstance(context);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_product, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        Product product = productList.get(position);

        holder.tvProductName.setText(product.name);
        holder.tvCategory.setText(product.category);
        holder.tvAddedAt.setText(product.addedAt);

        holder.btnDelete.setOnClickListener(v -> {
            db.productDao().deleteById(product.id);

            productList.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, productList.size());
        });
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    // ✅ ViewHolder class (ALL views must be here)
    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvProductName, tvCategory, tvAddedAt;
        ImageButton btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            tvProductName = itemView.findViewById(R.id.tvProductName);
            tvCategory    = itemView.findViewById(R.id.tvCategory);
            tvAddedAt     = itemView.findViewById(R.id.tvAddedAt); // ✅ FIXED
            btnDelete     = itemView.findViewById(R.id.btnDelete);
        }
    }
}