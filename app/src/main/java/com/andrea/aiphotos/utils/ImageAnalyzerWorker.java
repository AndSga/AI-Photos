package com.andrea.aiphotos.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import androidx.work.Data;

import com.andrea.aiphotos.CheckActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicReference;

import org.jtransforms.fft.FloatFFT_2D;

public class ImageAnalyzerWorker extends Worker {

    private static final String CHANNEL_ID = "analysis_channel";
    private static final int NOTIFICATION_ID = 101;

    public ImageAnalyzerWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        String uriString = getInputData().getString("IMAGE_URI");
        if (uriString == null) return Result.failure();

        try {
            Context context = getApplicationContext();
            Uri imageUri = Uri.parse(uriString);

            // 1. Caricamento e ridimensionamento (es. 256x256)
            InputStream imageStream = context.getContentResolver().openInputStream(imageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(imageStream);
            if (bitmap == null) return Result.failure();

            Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, 256, 256, true);
            float[][] grayscaleMatrix = convertToGrayscaleMatrix(resizedBitmap);

            // 2. Calcolo FFT 2D grezza
            int height = grayscaleMatrix.length;
            int width = grayscaleMatrix[0].length;
            float[] fftData = new float[height * width * 2];

            for (int i = 0; i < height; i++) {
                for (int j = 0; j < width; j++) {
                    fftData[2 * (i * width + j)] = grayscaleMatrix[i][j];
                    fftData[2 * (i * width + j) + 1] = 0.0f;
                }
            }

            FloatFFT_2D fft2D = new FloatFFT_2D(height, width);
            fft2D.complexForward(fftData);

            // Vettore magnitudo lineare (questo servirà a ONNX)
            float[] magnitudeForOnnx = new float[height * width];
            // Matrice 2D per generare l'immagine visiva
            float[][] magnitudeMatrix2D = new float[height][width];

            for (int i = 0; i < height; i++) {
                for (int j = 0; j < width; j++) {
                    int idx = i * width + j;
                    float real = fftData[2 * idx];
                    float imag = fftData[2 * idx + 1];
                    float mag = (float) Math.sqrt(real * real + imag * imag);

                    magnitudeForOnnx[idx] = mag;
                    magnitudeMatrix2D[i][j] = mag;
                }
            }

            // 3. GENERAZIONE BITMAP DELLA FFT (VISIBILE)
            Bitmap fftVisualBitmap = createFftBitmap(magnitudeMatrix2D);

            Bitmap fftVisualBitmapHighRes = Bitmap.createScaledBitmap(fftVisualBitmap, 1024, 1024, true);

            // Salva l'immagine della FFT in cache per renderla accessibile alla UI dell'app
            File cacheFile = new File(context.getCacheDir(), "fft_output.png");
            try (FileOutputStream out = new FileOutputStream(cacheFile)) {
                fftVisualBitmapHighRes.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            fftVisualBitmap.recycle();

            // 4. MOCKUP CLASSIFICAZIONE (In attesa di ONNX)
            float sum = 0;
            for (float v : magnitudeForOnnx) sum += v;
            float realProb = (sum % 2 == 0) ? 78.3f : 12.1f;
            float aiProb = 100f - realProb;

            // 5. Notifica finale
            String percentage = String.format("Reale: %.1f%% | AI: %.1f%%", realProb, aiProb);
            showNotification(realProb, aiProb);

            Data outputData = new Data.Builder()
                    .putString("RISULTATO_TESTO", percentage)
                    .putFloat("REAL", realProb)
                    .putFloat("AI", aiProb)
                    .build();

            return Result.success(outputData);

        } catch (Exception e) {
            e.printStackTrace();
            return Result.failure();
        }
    }

    private float[][] convertToGrayscaleMatrix(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        float[][] matrix = new float[height][width];
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = pixels[y * width + x];
                int r = (pixel >> 16) & 0xff;
                int g = (pixel >> 8) & 0xff;
                int b = pixel & 0xff;
                matrix[y][x] = 0.299f * r + 0.587f * g + 0.114f * b;
            }
        }
        return matrix;
    }

    /**
     * Prende la matrice matematica delle frequenze e la trasforma in un'immagine in scala di grigi
     */
    private Bitmap createFftBitmap(float[][] magnitudeMatrix) {
        int height = magnitudeMatrix.length;
        int width = magnitudeMatrix[0].length;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);

        // Trova il valore massimo per la normalizzazione logaritmica
        float maxVal = 0;
        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                float logMag = (float) Math.log(1 + magnitudeMatrix[i][j]);
                if (logMag > maxVal) maxVal = logMag;
            }
        }

        int[] pixels = new int[width * height];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // Applicazione dell'FFT SHIFT: Sposta le componenti continue (frequenze 0) al centro
                int shiftedY = (y + height / 2) % height;
                int shiftedX = (x + width / 2) % width;

                float logMag = (float) Math.log(1 + magnitudeMatrix[shiftedY][shiftedX]);

                // Scala il valore da 0.0-Max a un intero 0-255 per il colore grigio
                int gray = maxVal > 0 ? (int) ((logMag / maxVal) * 255) : 0;
                gray = Math.max(0, Math.min(255, gray)); // Clip di sicurezza

                // Crea il colore ARGB in scala di grigi
                pixels[y * width + x] = Color.rgb(gray, gray, gray);
            }
        }

        bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
        return bitmap;
    }

    private void showNotification(float real, float ai) {
        Context context = getApplicationContext();
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Analisi", NotificationManager.IMPORTANCE_DEFAULT);
            notificationManager.createNotificationChannel(channel);
        }

        // Puntiamo l'Intent ESATTAMENTE alla stessa Activity da cui è partito il calcolo
        Intent intent = new Intent(context, CheckActivity.class);

        // Flag fondamentali: dicono ad Android di NON duplicare l'Activity, ma di riprendere quella esistente
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        // Inseriamo un segnale per dire all'Activity che l'utente ha premuto la notifica
        intent.putExtra("AVVIATO_DA_NOTIFICA", true);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            flags |= PendingIntent.FLAG_MUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent, flags);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_gallery)
                .setContentTitle("Analisi Completata")
                .setContentText(String.format("Reale: %.1f%% | AI: %.1f%%", real, ai))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent) // Collega il click
                .setAutoCancel(true);

        notificationManager.notify(NOTIFICATION_ID, builder.build());
    }
}