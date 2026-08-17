package com.andrea.aiphotos.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.jtransforms.fft.DoubleFFT_2D;

public class ImageAnalyzer {
    private static final String CHANNEL_ID   = "image_analysis_channel";
    private static final String CHANNEL_NAME = "Analisi Immagine";
    private static final int    NOTIF_ID     = 1001;

    private static final int FFT_MAX_SIZE = 512;

    private final Context         context;
    private final Class<?>        resultActivityClass;
    private final OnnxClassifier  onnxClassifier;

    private final ExecutorService executor    = Executors.newSingleThreadExecutor();
    private final Handler         mainHandler = new Handler(Looper.getMainLooper());

    private static final String TAG = "ImageAnalyzer";

    public ImageAnalyzer(Context context,
                         Class<?> resultActivityClass,
                         OnnxClassifier onnxClassifier) {
        this.context             = context.getApplicationContext();
        this.resultActivityClass = resultActivityClass;
        this.onnxClassifier      = onnxClassifier;
        createNotificationChannel();
    }
    public interface FftCallback {
        void onFftReady(FftResult result);
    }

    public interface ClassificationCallback {
        void onClassificationReady(AnalysisResult result);
        default void onError(Exception e) {
            Log.w(TAG, "Errore: ", e);
        }
    }
    public static class FftResult {
        private final double[][] magnitude;
        private final SpectralFeatures features;
        private final int size;

        FftResult(double[][] magnitude, SpectralFeatures features, int size) {
            this.magnitude = magnitude;
            this.features  = features;
            this.size      = size;
        }

        public double[][] getMagnitude() { return magnitude; }
        public int getSize() { return size; }

        public float estimateAiPercent() {
            double hfScore = clamp((features.highFreqRatio   - 0.15) / (0.45 - 0.15), 0, 1);
            double flatScore = clamp((features.spectralFlatness - 0.05) / (0.30 - 0.05), 0, 1);
            double peakScore = clamp((features.peakToAvgRatio   - 5.0)  / (40.0 - 5.0), 0, 1);
            double score = 0.4 * hfScore + 0.35 * flatScore + 0.25 * peakScore;
            return (float) (score * 100.0);
        }

        private static double clamp(double v, double lo, double hi) {
            return Math.max(lo, Math.min(hi, v));
        }
    }

    public void analyze(Bitmap bitmap,
                        FftCallback fftCallback,
                        ClassificationCallback classCallback) {
        executor.execute(() -> {
            try {
                int fftN = nextPowerOf2(
                        Math.min(FFT_MAX_SIZE, Math.max(bitmap.getWidth(), bitmap.getHeight())));
                Bitmap scaled = Bitmap.createScaledBitmap(bitmap, fftN, fftN, true);
                float[][] gray = bitmapToGrayscale(scaled, fftN);
                scaled.recycle();

                double[][] mag = computeFFT2DMagnitude(gray, fftN);
                SpectralFeatures feat = extractFeatures(mag, fftN);
                FftResult fftResult = new FftResult(mag, feat, fftN);

                mainHandler.post(() -> fftCallback.onFftReady(fftResult));

                float aiFromFft = fftResult.estimateAiPercent();
                AnalysisResult fftOnly = new AnalysisResult(
                        100f - aiFromFft, aiFromFft, "FFT");
                mainHandler.post(() -> {
                    classCallback.onClassificationReady(fftOnly);
                    postNotification(fftOnly);
                });

                if (onnxClassifier != null) {
                    try {
                        AnalysisResult onnxResult = onnxClassifier.classify(bitmap);
                        mainHandler.post(() -> {
                            classCallback.onClassificationReady(onnxResult);
                            postNotification(onnxResult);
                        });
                    } catch (Exception e) {
                        Log.w(TAG, "Errore: ", e);
                    }
                }

            } catch (Exception e) {
                mainHandler.post(() -> classCallback.onError(e));
            }
        });
    }

    public void release() {
        executor.shutdown();
        if (onnxClassifier != null) onnxClassifier.release();
    }

    private float[][] bitmapToGrayscale(Bitmap bmp, int n) {
        int[] pixels = new int[n * n];
        bmp.getPixels(pixels, 0, n, 0, 0, n, n);
        float[][] g = new float[n][n];
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                int p = pixels[y * n + x];
                g[y][x] = (Color.red(p)   * 0.299f
                        + Color.green(p) * 0.587f
                        + Color.blue(p)  * 0.114f) / 255f;
            }
        return g;
    }

    private double[][] computeFFT2DMagnitude(float[][] gray, int n) {
        double[][] data = new double[n][2 * n];
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++)
                data[y][2 * x] = gray[y][x];

        DoubleFFT_2D fft = new DoubleFFT_2D(n, n);
        fft.complexForward(data);

        double[][] mag = new double[n][n];
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                double re = data[y][2 * x];
                double im = data[y][2 * x + 1];
                mag[y][x] = Math.log1p(Math.hypot(re, im));
            }

        return fftShift(mag, n);
    }

    private double[][] fftShift(double[][] m, int n) {
        double[][] s = new double[n][n];
        int h = n / 2;
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++)
                s[(y + h) % n][(x + h) % n] = m[y][x];
        return s;
    }

    static class SpectralFeatures {
        double highFreqRatio;
        double spectralFlatness;
        double peakToAvgRatio;
    }

    private SpectralFeatures extractFeatures(double[][] mag, int n) {
        SpectralFeatures f = new SpectralFeatures();
        int cx = n / 2;
        int cy = n / 2;
        double total = 0;
        double hfE = 0;
        double logSum = 0;
        double valSum = 0;
        double peak = 0;
        double lowR = n * 0.10;
        double hiR = n * 0.35;
        int cnt = 0;
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                double v = mag[y][x];
                double r = Math.hypot(x - (double)cx, y - (double)cy);
                total += v;
                if (r > lowR && r < hiR) hfE += v;
                if (v > 1e-10) { logSum += Math.log(v); valSum += v; cnt++; }
                if (v > peak) peak = v;
            }
        f.highFreqRatio    = total > 0 ? hfE / total : 0;
        double avg         = cnt > 0 ? valSum / cnt : 1;
        f.spectralFlatness = Math.exp(logSum / Math.max(cnt, 1)) / avg;
        f.peakToAvgRatio   = avg > 0 ? peak / avg : 0;
        return f;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("Risultati analisi immagine AI/reale");
            NotificationManager nm = (NotificationManager)
                    context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private void postNotification(AnalysisResult result) {
        Intent intent = new Intent(context, resultActivityClass);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("real_percent", result.getRealPercent());
        intent.putExtra("ai_percent", result.getAiPercent());
        intent.putExtra("method", result.getMethod());

        PendingIntent pi = PendingIntent.getActivity(
                context, NOTIF_ID, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder notif =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_menu_gallery)
                        .setContentTitle("Analisi completata")
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setContentIntent(pi)
                        .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID, notif.build());
        } catch (SecurityException e) {
            Log.w(TAG, "Errore: ", e);
        }
    }

    private static int nextPowerOf2(int n) {
        int p = 1;
        while (p < n) p <<= 1;
        return p;
    }
}