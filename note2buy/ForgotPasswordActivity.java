package com.example.note2buy;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.note2buy.database.AppDatabase;
import com.example.note2buy.database.User;

public class ForgotPasswordActivity extends AppCompatActivity {

    EditText    emailInput, passwordInput;
    Button      verifyBtn;
    AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        db            = AppDatabase.getInstance(this);
        emailInput    = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        verifyBtn     = findViewById(R.id.verifyBtn);

        verifyBtn.setOnClickListener(v -> verifyUser());
    }

    private void verifyUser() {
        String email    = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        User user = db.userDao().getUserByEmail(email);

        if (user != null && user.password.equals(password)) {
            Intent intent = new Intent(this, GraphicalPasswordActivity.class);
            intent.putExtra("email", email);
            intent.putExtra("password", password);
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, "User not found. Please register.",
                    Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, RegisterActivity.class));
            finish();
        }
    }
}