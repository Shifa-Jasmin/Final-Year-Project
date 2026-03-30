package com.example.note2buy;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.note2buy.database.AppDatabase;
import com.example.note2buy.database.User;

public class RegisterActivity extends AppCompatActivity {

    EditText emailInput, passwordInput, confirmPasswordInput;
    Button   setPatternBtn;
    TextView loginLink;
    AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db                   = AppDatabase.getInstance(this);
        emailInput           = findViewById(R.id.emailInput);
        passwordInput        = findViewById(R.id.passwordInput);
        confirmPasswordInput = findViewById(R.id.confirmPasswordInput);
        setPatternBtn        = findViewById(R.id.setPatternBtn);
        loginLink            = findViewById(R.id.loginLink);

        setPatternBtn.setOnClickListener(v -> {
            String email           = emailInput.getText().toString().trim();
            String password        = passwordInput.getText().toString();
            String confirmPassword = confirmPasswordInput.getText().toString();

            if (email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
                Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!email.matches("^[a-zA-Z0-9._%+-]+@gmail\\.com$")) {
                Toast.makeText(this, "Enter valid Gmail ID", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!password.matches("^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[@#$%^&+=!]).{6,}$")) {
                Toast.makeText(this,
                        "Password must contain Capital, Small, Number, Special & 6+ chars",
                        Toast.LENGTH_LONG).show();
                return;
            }
            if (!password.equals(confirmPassword)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }

            User existing = db.userDao().getUserByEmail(email);
            if (existing != null) {
                Toast.makeText(this, "Email already registered. Please login.",
                        Toast.LENGTH_LONG).show();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
                return;
            }

            Intent intent = new Intent(this, GraphicalPasswordActivity.class);
            intent.putExtra("email", email);
            intent.putExtra("password", password);
            startActivity(intent);
            finish();
        });

        loginLink.setOnClickListener(v ->
                startActivity(new Intent(this, LoginActivity.class)));
    }
}