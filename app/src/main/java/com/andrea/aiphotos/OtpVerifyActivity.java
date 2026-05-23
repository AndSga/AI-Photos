package com.andrea.aiphotos;

import static androidx.core.content.ContextCompat.startActivity;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputLayout;

public class OtpVerifyActivity extends AppCompatActivity {

    private EditText otpCode;
    private TextInputLayout otpLayout;
    private String otp;
    private String email;

    private int tentativi = 0;
    private static final int MAX_TENTATIVI = 5;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_otp_verify);

        otpLayout = findViewById(R.id.otpField);
        otpCode = findViewById(R.id.otpInput);

        otp = getIntent().getStringExtra("otp_code");
        email = getIntent().getStringExtra("email");

        automaticSumbit();

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void automaticSumbit(){
        otpCode.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                String code = otpCode.getText().toString().trim();

                if(code.length() == 6){
                    if(otp.equals(code)){
                        Toast.makeText(OtpVerifyActivity.this, "Codice corretto", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(OtpVerifyActivity.this, NewPwdActivity.class);
                        intent.putExtra("email", email);
                        startActivity(intent);
                        finish();
                    }
                    else{
                        tentativi++;
                        if (tentativi == MAX_TENTATIVI){
                            Toast.makeText(OtpVerifyActivity.this, "Troppi tentativi. Accesso bloccato", Toast.LENGTH_LONG).show();
                            sendNotification();
                            Intent loginIntent = new Intent(OtpVerifyActivity.this, MainActivity.class);
                            loginIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(loginIntent);
                            finish();
                        }
                        else{
                            otpLayout.setError("Codice errato. Tentativi rimasti: " + tentativi);
                        }
                    }
                }
                else{
                    otpLayout.setError("Inserire 6 cifre");
                }
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                otpLayout.setError(null);
            }
        });
    }

    private void sendNotification(){
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "security_alert_channel";

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Avvisi di Sicurezza", NotificationManager.IMPORTANCE_HIGH);
            notificationManager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.stat_sys_warning) // Icona di avviso / triangolo
                .setContentTitle("Avviso di Sicurezza")
                .setContentText("Rilevati 5 tentativi falliti di reset password per l'account: " + email)
                .setStyle(new NotificationCompat.BigTextStyle().bigText("Rilevati 5 tentativi falliti di inserimento OTP per l'account " + email + ". Se non sei stato tu, proteggi il tuo account."))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        notificationManager.notify(2, builder.build());
    }
}