package com.example.note2buy.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ProductDao {

    @Insert
    void insert(Product product);

    @Query("SELECT * FROM products")
    List<Product> getAll();

    @Query("DELETE FROM products WHERE id = :id")
    void deleteById(int id);

    @Query("SELECT DISTINCT category FROM products")
    List<String> getDistinctCategories();
}
