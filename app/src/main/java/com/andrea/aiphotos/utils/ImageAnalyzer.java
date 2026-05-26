package com.andrea.aiphotos.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Libreria matematica per la FFT
import org.jtransforms.fft.FloatFFT_2D;

// ONNX Runtime
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

public class ImageAnalyzer {

    public interface AnalysisCallback {
        void onResult(float realPercentage, float aiPercentage);
        void onError(Exception e);
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Context context;
    private OrtEnvironment env;
    private OrtSession session;

    public ImageAnalyzer(Context context, String modelPath) {
        this.context = context;
        initOnnx(modelPath);
    }

    private void initOnnx(String modelPath) {
        try {
            this.env = OrtEnvironment.getEnvironment();
            this.session = env.createSession(modelPath, new OrtSession.SessionOptions());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void analyzeImage(final Uri imageUri, final AnalysisCallback callback) {
        executor.execute(() -> {
            try {
                InputStream imageStream = context.getContentResolver().openInputStream(imageUri);
                Bitmap bitmap = BitmapFactory.decodeStream(imageStream);
                if (bitmap == null) throw new IllegalArgumentException("Impossibile caricare l'immagine.");

                // Cambia 256x256 con la dimensione esatta richiesta dal tuo modello .onnx
                Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, 256, 256, true);
                float[][] grayscaleMatrix = convertToGrayscaleMatrix(resizedBitmap);

                // Calcolo FFT reale tramite JTransforms
                float[] fftMagnitudeSpectrum = compute2DFFT(grayscaleMatrix);

                // Inferenza ONNX
                float[] percentages = inferenceWithOnnx(fftMagnitudeSpectrum);

                callback.onResult(percentages[0], percentages[1]);

            } catch (Exception e) {
                callback.onError(e);
            }
        });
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

    private float[] compute2DFFT(float[][] input) {
        int height = input.length;
        int width = input[0].length;

        // JTransforms richiede array 1D di dimensione (H * W * 2) per alternare Reale e Immaginario
        float[] fftData = new float[height * width * 2];

        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                fftData[2 * (i * width + j)] = input[i][j]; // Parte reale (pixel)
                fftData[2 * (i * width + j) + 1] = 0.0f;    // Parte immaginaria
            }
        }

        // Calcolo effettivo in-place della FFT
        FloatFFT_2D fft2D = new FloatFFT_2D(height, width);
        fft2D.complexForward(fftData);

        // Estrazione dello spettro di magnitudo per il modello ONNX
        float[] magnitude = new float[height * width];
        for (int i = 0; i < magnitude.length; i++) {
            float real = fftData[2 * i];
            float imag = fftData[2 * i + 1];
            magnitude[i] = (float) Math.sqrt(real * real + imag * imag);
        }

        return magnitude;
    }

    private float[] inferenceWithOnnx(float[] fftInput) throws Exception {
        if (session == null || env == null) throw new IllegalStateException("Modello ONNX non pronto.");

        long[] shape = new long[]{1, fftInput.length};
        FloatBuffer buffer = FloatBuffer.wrap(fftInput);

        String inputName = session.getInputNames().iterator().next();
        try (OnnxTensor inputTensor = OnnxTensor.createTensor(env, buffer, shape);
             OrtSession.Result results = session.run(Collections.singletonMap(inputName, inputTensor))) {
            float[][] outputValues = (float[][]) results.get(0).getValue();

            float realProb = outputValues[0][0];
            float aiProb = outputValues[0][1];

            float total = realProb + aiProb;
            if (total > 0) {
                realProb = (realProb / total) * 100;
                aiProb = (aiProb / total) * 100;
            }

            return new float[]{realProb, aiProb};
        }
    }

    public void close() {
        try {
            if (session != null) {
                session.close();
            }
            if (env != null) {
                env.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            executor.shutdown();
        }
    }
}
