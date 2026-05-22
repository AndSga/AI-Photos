package com.andrea.aiphotos.utils;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.andrea.aiphotos.DBHelper;
import com.andrea.aiphotos.R;

public class NewPwdActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_new_pwd);
        DBHelper helper = new DBHelper(this);
        String email = getIntent().getStringExtra("email");

        EditText newPwdInput = findViewById(R.id.newPwdInput);
        EditText newPwdRepInput = findViewById(R.id.newPwdRepInput);
        Button button = findViewById(R.id.newSubmitButton);

        button.setOnClickListener(v -> {
            String password = newPwdInput.getText().toString();
            String repeatPassword = newPwdRepInput.getText().toString();

            if (email == null || password.isEmpty() || repeatPassword.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            } else if (!password.equals(repeatPassword)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
            } else {
                boolean isUpdated = helper.updatePassword(email, password);
                if (isUpdated) {
                    Toast.makeText(this, "Password updated successfully", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(this, "Failed to update password", Toast.LENGTH_SHORT).show();
                }
            }
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}