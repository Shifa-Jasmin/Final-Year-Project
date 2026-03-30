package com.example.note2buy.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "products")
public class Product {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String name;
    public String category;
    public String addedAt;  // ← ADD THIS

    public Product(String name, String category, String addedAt) {
        this.name     = name;
        this.category = category;
        this.addedAt  = addedAt;  // ← ADD THIS
    }
}