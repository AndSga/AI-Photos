package com.andrea.aiphotos.utils;

import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.text.BoringLayout;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import com.andrea.aiphotos.DBHelper;
import com.andrea.aiphotos.OtpCode;
import com.andrea.aiphotos.OtpVerifyActivity;

import java.security.SecureRandom;

public class Utils {

    public static String generaCodiceOTP() {
        SecureRandom random = new SecureRandom();
        // Genera un numero compreso tra 100000 e 999999
        int numero = 100000 + random.nextInt(900000);
        return String.valueOf(numero);
    }

    public static boolean isOtpExpired(long timestamp) {
        // Scade dopo 15 minuti (15 * 60 * 1000 ms)
        long currentTime = System.currentTimeMillis();
        return (currentTime - timestamp) > (15 * 60 * 1000);
    }

    public static Boolean inviaEmailOTP(Context context, String email) {
        String otp = generaCodiceOTP();
        OtpCode otpCode = new OtpCode(email, otp, System.currentTimeMillis());
        DBHelper helper = new DBHelper(context);

        Boolean inserted = helper.insertOtp(otpCode);
        if(!inserted){
            Toast.makeText(context, "Problema nella creazione del codice", Toast.LENGTH_SHORT).show();
            return false;
        }

        Intent verifyIntent = new Intent(context, OtpVerifyActivity.class);
        verifyIntent.putExtra("otp_code", otp);
        verifyIntent.putExtra("email", email);
        verifyIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(verifyIntent);

        creaNotificaMail(context, email, otp);
        return true;
    }

    private static void creaNotificaMail(Context context, String email, String otp) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "simulated_email_channel";

        // Su Android 8.0+ serve il canale di notifica
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Email Simulate", NotificationManager.IMPORTANCE_DEFAULT);
            notificationManager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_email) // Icona a forma di busta delle lettere
                .setContentTitle("Reset Password - " + email)
                .setContentText("Codice OTP: " + otp)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        notificationManager.notify(1, builder.build());
    }
}
