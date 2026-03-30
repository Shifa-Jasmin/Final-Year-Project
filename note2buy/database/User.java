package com.example.note2buy.database;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class User {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String email;
    public String password;
    public String graphicalPassword;

    public User(String email, String password, String graphicalPassword) {
        this.email = email;
        this.password = password;
        this.graphicalPassword = graphicalPassword;
    }

    @Ignore
    public User(String email, String password) {
        this.email = email;
        this.password = password;
    }
}