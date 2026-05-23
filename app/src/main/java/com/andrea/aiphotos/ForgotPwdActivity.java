package com.andrea.aiphotos;

import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;
import static com.andrea.aiphotos.utils.Utils.inviaEmailOTP;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ForgotPwdActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_forgot_pwd);
        DBHelper helper = new DBHelper(this);

        EditText emailInput = findViewById(R.id.forgotEmailInput);
        Button button = findViewById(R.id.forgotSubmitButton);

        button.setOnClickListener(v -> {
            String email = emailInput.getText().toString();

            if (email.isEmpty()) {
                Toast.makeText(ForgotPwdActivity.this, "Inserire email", Toast.LENGTH_SHORT).show();
            } else {
                Boolean check = helper.checkEmail(email);
                if (check) {
                    if(inviaEmailOTP(this, email)) {
                        Toast.makeText(ForgotPwdActivity.this, "Codice inviato", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                    else {
                        Intent intent = new Intent(this, MainActivity.class);
                        intent.addFlags(FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    }
                } else {
                    Toast.makeText(ForgotPwdActivity.this, "Email non trovata", Toast.LENGTH_SHORT).show();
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