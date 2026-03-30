package com.example.note2buy;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.note2buy.database.AppDatabase;
import com.example.note2buy.database.User;

import java.util.ArrayList;

public class GraphicalPasswordActivity extends AppCompatActivity {

    GridLayout imageGrid;
    Button     savePatternBtn;
    ImageView[] images;

    ArrayList<String> selectedOrder = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_graphical_password);

        imageGrid      = findViewById(R.id.imageGrid);
        savePatternBtn = findViewById(R.id.savePatternBtn);

        images = new ImageView[]{
                findViewById(R.id.img1), findViewById(R.id.img2),
                findViewById(R.id.img3), findViewById(R.id.img4),
                findViewById(R.id.img5), findViewById(R.id.img6)
        };

        for (ImageView img : images)
            img.setOnClickListener(v -> selectImage(img));

        savePatternBtn.setOnClickListener(v -> saveToDatabase());
    }

    private void selectImage(ImageView img) {
        String tag = img.getTag().toString();
        if (selectedOrder.contains(tag)) {
            selectedOrder.remove(tag);
            img.setBackground(null);
        } else {
            selectedOrder.add(tag);
            img.setBackgroundResource(R.drawable.image_border);
        }
    }

    private void saveToDatabase() {
        if (selectedOrder.size() < 4) {
            Toast.makeText(this, "Select at least 4 images", Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder pattern = new StringBuilder();
        for (String tag : selectedOrder) pattern.append(tag).append("-");

        String email    = getIntent().getStringExtra("email");
        String password = getIntent().getStringExtra("password");

        if (email == null || password == null) {
            Toast.makeText(this, "Missing user data", Toast.LENGTH_SHORT).show();
            return;
        }

        AppDatabase db   = AppDatabase.getInstance(this);
        User existingUser = db.userDao().getUserByEmail(email);

        if (existingUser != null) {
            existingUser.graphicalPassword = pattern.toString();
            existingUser.password          = password;
            db.userDao().update(existingUser);
            Toast.makeText(this, "Password Updated Successfully", Toast.LENGTH_LONG).show();
        } else {
            db.userDao().insert(new User(email, password, pattern.toString()));
            Toast.makeText(this, "Registration Successful!", Toast.LENGTH_LONG).show();
        }

        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}