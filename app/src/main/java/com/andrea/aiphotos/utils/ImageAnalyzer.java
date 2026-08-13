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

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

public class ImageAnalyzer {
    private static final String CHANNEL_ID   = "image_analysis_channel";
    private static final String CHANNEL_NAME = "Analisi Immagine";
    private static final int    NOTIF_ID     = 1001;

    private static final int FFT_MAX_SIZE = 512;

    private final Context         context;
    private final Class<?>        resultActivityClass;
    private final OnnxClassifier  onnxClassifier;

    // Pool con 2 thread: uno per FFT, uno per ONNX
    private final ExecutorService executor    = Executors.newFixedThreadPool(2);
    private final Handler         mainHandler = new Handler(Looper.getMainLooper());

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
        default void onError(Exception e) { e.printStackTrace(); }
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
        public SpectralFeatures getFeatures() { return features; }
        public int getSize() { return size; }

        // Stima "senza AI", basata solo sulle 3 metriche spettrali.
        // Soglie empiriche: vanno calibrate su un tuo set di foto reali/AI note.
        public float estimateAiPercent() {
            double hfScore   = clamp((features.highFreqRatio   - 0.15) / (0.45 - 0.15), 0, 1);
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

                // 1) Prima battuta: verdetto SOLO dalla FFT (come richiesto dalle specifiche)
                float aiFromFft = fftResult.estimateAiPercent();
                AnalysisResult fftOnly = new AnalysisResult(
                        100f - aiFromFft, aiFromFft, "FFT",
                        feat.highFreqRatio, feat.spectralFlatness, feat.peakToAvgRatio);
                mainHandler.post(() -> {
                    classCallback.onClassificationReady(fftOnly);
                    postNotification(fftOnly);
                });

                // 2) Se il modello ONNX è disponibile, rifinisce il risultato (opzionale)
                if (onnxClassifier != null) {
                    try {
                        AnalysisResult onnxResult = onnxClassifier.classify(bitmap, feat);
                        mainHandler.post(() -> {
                            classCallback.onClassificationReady(onnxResult);
                            postNotification(onnxResult);
                        });
                    } catch (Exception e) {
                        e.printStackTrace(); // ONNX opzionale: resta valido il risultato FFT già mostrato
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
        double[][] re = new double[n][n];
        double[][] im = new double[n][n];

        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++)
                re[y][x] = gray[y][x];

        double[] rBuf = new double[n], iBuf = new double[n];
        for (int y = 0; y < n; y++) {
            System.arraycopy(re[y], 0, rBuf, 0, n);
            fft1D(rBuf, iBuf);
            re[y] = rBuf.clone();
            im[y] = iBuf.clone();
            rBuf = new double[n]; iBuf = new double[n];
        }

        double[] cR = new double[n], cI = new double[n];
        for (int x = 0; x < n; x++) {
            for (int y = 0; y < n; y++) { cR[y] = re[y][x]; cI[y] = im[y][x]; }
            fft1D(cR, cI);
            for (int y = 0; y < n; y++) { re[y][x] = cR[y]; im[y][x] = cI[y]; }
            cR = new double[n]; cI = new double[n];
        }

        double[][] mag = new double[n][n];
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++)
                mag[y][x] = Math.log1p(Math.hypot(re[y][x], im[y][x]));

        return fftShift(mag, n);
    }

    private void fft1D(double[] re, double[] im) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) {
                double t; t = re[i]; re[i] = re[j]; re[j] = t;
                t = im[i]; im[i] = im[j]; im[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = -2 * Math.PI / len;
            double wR  = Math.cos(ang), wI = Math.sin(ang);
            for (int i = 0; i < n; i += len) {
                double uR = 1.0, uI = 0.0;
                for (int j = 0; j < len / 2; j++) {
                    int a = i + j, b = i + j + len / 2;
                    double tR = uR * re[b] - uI * im[b];
                    double tI = uR * im[b] + uI * re[b];
                    re[b] = re[a] - tR; im[b] = im[a] - tI;
                    re[a] += tR;        im[a] += tI;
                    double nR = uR * wR - uI * wI;
                    uI = uR * wI + uI * wR;
                    uR = nR;
                }
            }
        }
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
        int cx = n / 2, cy = n / 2;
        double total = 0, hfE = 0, logSum = 0, valSum = 0, peak = 0;
        double lowR = n * 0.10, hiR = n * 0.35;
        int cnt = 0;
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                double v = mag[y][x];
                double r = Math.hypot(x - cx, y - cy);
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
        intent.putExtra("real_percent",      result.getRealPercent());
        intent.putExtra("ai_percent",        result.getAiPercent());
        intent.putExtra("method",            result.getMethod());
        intent.putExtra("high_freq_ratio",   result.getHighFreqRatio());
        intent.putExtra("spectral_flatness", result.getSpectralFlatness());
        intent.putExtra("peak_to_avg_ratio", result.getPeakToAvgRatio());

        PendingIntent pi = PendingIntent.getActivity(
                context, NOTIF_ID, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String label = result.getAiPercent() >= 50f ? "AI-generated" : "Reale";
        String body  = String.format("%.0f%% reale  •  %.0f%% AI  [%s]",
                result.getRealPercent(), result.getAiPercent(), result.getMethod());

        NotificationCompat.Builder notif =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_menu_gallery)
                        .setContentTitle("Analisi completata: " + label)
                        .setContentText(body)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setContentIntent(pi)
                        .setAutoCancel(true);

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID, notif.build());
        } catch (SecurityException ignored) {
        }
    }

    private static int nextPowerOf2(int n) {
        int p = 1; while (p < n) p <<= 1; return p;
    }
}