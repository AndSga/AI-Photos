package com.andrea.aiphotos;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.andrea.aiphotos.model.User;

public class SignUpActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_up);
        DBHelper helper = new DBHelper(this);

        Button submit = findViewById(R.id.submitButton);
        loginRedirect(submit, helper);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    void loginRedirect(Button button, DBHelper helper){
        EditText username = findViewById(R.id.emailInput);
        EditText password = findViewById(R.id.passInput);
        button.setOnClickListener(v -> {
            String email = username.getText().toString().trim();
            String pass = password.getText().toString().trim();

            if (email.isEmpty()){
                Toast.makeText(this, "Email obbligatoria", Toast.LENGTH_SHORT).show();
            } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Email non valida", Toast.LENGTH_SHORT).show();
            } else {
                if (pass.isEmpty()) {
                    Toast.makeText(this, "Password obbligatoria", Toast.LENGTH_SHORT).show();
                } else if(pass.length() < 8){
                    Toast.makeText(this, "Password troppo corta. Minimo 8 caratteri.", Toast.LENGTH_SHORT).show();
                }
                else {
                    User user;
                    user = new User(email, pass);
                    boolean inserted = helper.insertData(user);
                    if (inserted) {
                        Toast.makeText(this, "Registrazione completata", Toast.LENGTH_SHORT).show();
                        clearViews(username, password);
                        Intent intent = new Intent(this, MainActivity.class);
                        startActivity(intent);
                        finish();
                    } else {
                        Toast.makeText(this, "Errore durante la registrazione", Toast.LENGTH_SHORT).show();
                        clearViews(username, password);
                    }
                }
            }
        });
    }

    void clearViews(EditText email, EditText pw){
        email.setText("");
        pw.setText("");
        email.clearFocus();
        pw.clearFocus();
    }
}