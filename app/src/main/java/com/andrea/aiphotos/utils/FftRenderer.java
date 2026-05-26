package com.andrea.aiphotos.utils;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.widget.ImageView;

public class FftRenderer {

    private static final int[][] MAGMA = {
            {  0,   0,   4 },   // 0.0  – nero quasi puro
            { 28,  16,  68 },   // 0.1  – viola scuro
            { 79,  18, 123 },   // 0.2  – viola
            {129,  37, 129 },   // 0.3  – viola-rosa
            {181,  54, 122 },   // 0.4  – magenta
            {229,  80,  96 },   // 0.5  – rosso-arancio
            {251, 135,  97 },   // 0.6  – arancio chiaro
            {254, 190, 133 },   // 0.7  – pesca
            {254, 228, 178 },   // 0.8  – crema
            {252, 253, 191 },   // 0.9  – giallo pallido
            {252, 255, 164 },   // 1.0  – quasi bianco-giallo
    };

    public static void render(ImageAnalyzer.FftResult fftResult, ImageView target) {
        Bitmap bmp = toBitmap(fftResult.getMagnitude(), fftResult.getSize());
        Bitmap annotated = annotate(bmp, fftResult.getFeatures());
        target.setImageBitmap(annotated);
    }

    public static Bitmap toBitmap(ImageAnalyzer.FftResult fftResult) {
        return toBitmap(fftResult.getMagnitude(), fftResult.getSize());
    }

    private static Bitmap toBitmap(double[][] mag, int n) {
        // 1. Trova min e max per normalizzare
        double min = Double.MAX_VALUE, max = Double.MIN_VALUE;
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                double v = mag[y][x];
                if (v < min) min = v;
                if (v > max) max = v;
            }
        double range = (max - min) > 1e-10 ? (max - min) : 1.0;

        // 2. Crea bitmap e colora ogni pixel
        int[] pixels = new int[n * n];
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                float t = (float) ((mag[y][x] - min) / range); // [0, 1]
                pixels[y * n + x] = magmaColor(t);
            }

        return Bitmap.createBitmap(pixels, n, n, Bitmap.Config.ARGB_8888);
    }

    private static Bitmap annotate(Bitmap src,
                                   ImageAnalyzer.SpectralFeatures feat) {
        int n = src.getWidth();

        // Crea copia mutabile
        Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
        Canvas  canvas = new Canvas(out);
        Paint   paint  = new Paint(Paint.ANTI_ALIAS_FLAG);

        float cx = n / 2f, cy = n / 2f;

        // Cerchio separatore BF/AF (raggio = 10% * n/2 = il lowR della FFT)
        float rLow  = n * 0.10f;
        float rHigh = n * 0.35f;

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(Color.argb(180, 255, 255, 255));
        // Cerchio bassa frequenza
        setDash(paint, 6f, 4f);
        canvas.drawCircle(cx, cy, rLow, paint);
        // Cerchio alta frequenza
        setDash(paint, 4f, 6f);
        canvas.drawCircle(cx, cy, rHigh, paint);

        paint.setPathEffect(null);
        paint.setStyle(Paint.Style.FILL);

        // Etichetta "DC" al centro
        float textSz = n * 0.045f;
        paint.setTextSize(textSz);
        paint.setTypeface(Typeface.MONOSPACE);
        paint.setColor(Color.WHITE);
        canvas.drawText("DC", cx + 4, cy - 4, paint);

        // Etichetta "HF" sul bordo del cerchio esterno
        paint.setColor(Color.argb(200, 255, 220, 100));
        canvas.drawText("HF", cx + rHigh + 4, cy, paint);

        // Banda di feature in basso
        float barH   = n * 0.14f;
        float barTop = n - barH;
        paint.setColor(Color.argb(160, 0, 0, 0));
        canvas.drawRect(0, barTop, n, n, paint);

        paint.setColor(Color.WHITE);
        paint.setTextSize(n * 0.038f);
        float lineH = n * 0.044f;
        float tx = n * 0.03f;

        canvas.drawText(String.format("HFR  %.3f", feat.highFreqRatio),
                tx, barTop + lineH, paint);
        canvas.drawText(String.format("SF   %.3f", feat.spectralFlatness),
                tx, barTop + lineH * 2, paint);
        canvas.drawText(String.format("PAR  %.1f",  feat.peakToAvgRatio),
                tx, barTop + lineH * 3, paint);

        return out;
    }

    private static int magmaColor(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float scaled = t * (MAGMA.length - 1);
        int   lo     = (int) scaled;
        int   hi     = Math.min(lo + 1, MAGMA.length - 1);
        float frac   = scaled - lo;

        int r = lerp(MAGMA[lo][0], MAGMA[hi][0], frac);
        int g = lerp(MAGMA[lo][1], MAGMA[hi][1], frac);
        int b = lerp(MAGMA[lo][2], MAGMA[hi][2], frac);
        return Color.argb(255, r, g, b);
    }

    private static int lerp(int a, int b, float t) {
        return Math.round(a + (b - a) * t);
    }

    private static void setDash(Paint p, float on, float off) {
        p.setPathEffect(new android.graphics.DashPathEffect(
                new float[]{ on, off }, 0));
    }
}
