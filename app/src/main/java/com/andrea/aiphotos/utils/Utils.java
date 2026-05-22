package com.andrea.aiphotos.utils;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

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

    public static void inviaEmailOTP(Context context, String email) {
        //System.out.println("Invio OTP " + otp + " all'indirizzo: " + email);

        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:"));

        String otp = generaCodiceOTP();
        intent.putExtra(Intent.EXTRA_EMAIL, new String[]{email});
        intent.putExtra(Intent.EXTRA_SUBJECT, "Codice di Reset Password");
        intent.putExtra(Intent.EXTRA_TEXT, "Il tuo codice di verifica è: " + otp);

        if (intent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(intent);
        } else {
            Toast.makeText(context, "Nessuna app di posta trovata", Toast.LENGTH_SHORT).show();
        }
    }
}
