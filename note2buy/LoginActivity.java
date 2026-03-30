package com.example.note2buy;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.note2buy.database.AppDatabase;
import com.example.note2buy.database.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LoginActivity extends AppCompatActivity {

    GridLayout  imageGrid;
    Button      loginBtn;
    TextView    forgotPassword;
    ImageView[] imageViews;

    ArrayList<String> selectedOrder = new ArrayList<>();
    AppDatabase db;

    int[] imageIds = {
            R.drawable.image1, R.drawable.image2, R.drawable.image3,
            R.drawable.image4, R.drawable.image5, R.drawable.image6
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        db            = AppDatabase.getInstance(this);
        imageGrid     = findViewById(R.id.imageGrid);
        loginBtn      = findViewById(R.id.loginBtn);
        forgotPassword = findViewById(R.id.forgotPassword);

        imageViews = new ImageView[]{
                findViewById(R.id.img1), findViewById(R.id.img2),
                findViewById(R.id.img3), findViewById(R.id.img4),
                findViewById(R.id.img5), findViewById(R.id.img6)
        };

        shuffleImages();

        for (ImageView img : imageViews)
            img.setOnClickListener(v -> selectImage(img));

        loginBtn.setOnClickListener(v -> verifyLogin());

        forgotPassword.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));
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

    private void verifyLogin() {
        if (selectedOrder.size() < 4) {
            Toast.makeText(this, "Select at least 4 images", Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder enteredPattern = new StringBuilder();
        for (String tag : selectedOrder)
            enteredPattern.append(tag).append("-");

        List<User> users = db.userDao().getAllUsers();
        if (users.isEmpty()) {
            Toast.makeText(this, "No users found. Please register.", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean loginSuccess = false;
        for (User user : users) {
            if (enteredPattern.toString().equals(user.graphicalPassword)) {
                loginSuccess = true;
                break;
            }
        }

        if (loginSuccess) {
            Toast.makeText(this, "Login Successful!", Toast.LENGTH_LONG).show();
            Intent intent = new Intent(this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        } else {
            Toast.makeText(this, "Wrong Graphical Password", Toast.LENGTH_SHORT).show();
            resetSelection();
        }
    }

    private void resetSelection() {
        selectedOrder.clear();
        for (ImageView img : imageViews) img.setBackground(null);
    }

    private void shuffleImages() {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < imageIds.length; i++) list.add(i);
        Collections.shuffle(list);

        for (int i = 0; i < imageViews.length; i++) {
            int index = list.get(i);
            imageViews[i].setImageResource(imageIds[index]);
            imageViews[i].setTag("image" + (index + 1));
            imageViews[i].setBackground(null);
        }
        selectedOrder.clear();
    }
}