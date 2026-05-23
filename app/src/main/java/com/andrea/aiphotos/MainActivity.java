package com.andrea.aiphotos;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.andrea.aiphotos.model.User;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // Tiramisu corrisponde ad Android 13
            // Controlliamo se l'utente ci ha già dato il permesso in passato
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                // Se non lo ha ancora fatto, mostriamo la finestra di dialogo nativa di Android
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        DBHelper helper = new DBHelper(this);

        Button registration = findViewById(R.id.signUpButton);
        registration.setOnClickListener(v -> {
            Intent intent = new Intent(this, SignUpActivity.class);
            startActivity(intent);
            finish();
        });

        Button forgot = findViewById(R.id.forgotPasswordButton);
        forgot.setOnClickListener(v->{
            Intent intent = new Intent(this, ForgotPwdActivity.class);
            startActivity(intent);
        });

        Button submit = findViewById(R.id.accessButton);
        onSubmit(submit, helper);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    void onSubmit(Button button, DBHelper helper){
        EditText username = findViewById(R.id.accessEmailInput);
        EditText password = findViewById(R.id.accessPassInput);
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
                    boolean isCorrect = helper.checkEmailPassword(user);
                    if (isCorrect) {
                        Toast.makeText(this, "Accesso completato", Toast.LENGTH_SHORT).show();
                        clearViews(username, password);
                        Intent intent = new Intent(MainActivity.this, InsertActivity.class);
                        startActivity(intent);
                        finish();
                    } else {
                        Toast.makeText(this, "Errore durante l'accesso", Toast.LENGTH_SHORT).show();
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