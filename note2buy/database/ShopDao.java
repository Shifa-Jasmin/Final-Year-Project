package com.example.note2buy.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ShopDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Shop> shops);

    @Query("SELECT * FROM shops WHERE category = :category")
    List<Shop> getShopsByCategory(String category);

    @Query("SELECT * FROM shops")
    List<Shop> getAllShops();

    @Query("DELETE FROM shops")
    void deleteAll();
}