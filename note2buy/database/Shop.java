package com.example.note2buy.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "shops")
public class Shop {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String name;
    public String category;
    public double latitude;
    public double longitude;
    public String address;
    public String placeId;
    public float rating;

    public Shop(String name, String category, double latitude, double longitude,
                String address, String placeId, float rating) {
        this.name     = name;
        this.category = category;
        this.latitude = latitude;
        this.longitude = longitude;
        this.address  = address;
        this.placeId  = placeId;
        this.rating   = rating;
    }
}