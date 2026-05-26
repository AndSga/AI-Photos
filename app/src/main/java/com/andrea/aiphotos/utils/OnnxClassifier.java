package com.andrea.aiphotos.utils;

import android.content.Context;
import android.graphics.Bitmap;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.Collections;

public class OnnxClassifier {
    public static final int INPUT_H = 224;
    public static final int INPUT_W = 224;

    private static final String INPUT_NAME  = "input";

    private static final String OUTPUT_NAME = "output";

    private static final float[] MEAN = { 0.485f, 0.456f, 0.406f };
    private static final float[] STD  = { 0.229f, 0.224f, 0.225f };

    private final OrtEnvironment env;
    private final OrtSession     session;
    public OnnxClassifier(Context context, String assetPath) throws Exception {
        env = OrtEnvironment.getEnvironment();

        OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
        opts.setIntraOpNumThreads(2);
        opts.setInterOpNumThreads(1);

        byte[] modelBytes = readAsset(context, assetPath);
        session = env.createSession(modelBytes, opts);
    }

    public AnalysisResult classify(Bitmap original,
                                   ImageAnalyzer.SpectralFeatures fftFeats) throws Exception {

        Bitmap resized = Bitmap.createScaledBitmap(original, INPUT_W, INPUT_H, true);

        float[] inputData = buildInputTensor(resized);
        if (resized != original) resized.recycle();

        long[] shape = { 1L, 3L, INPUT_H, INPUT_W };

        OnnxTensor inputTensor = OnnxTensor.createTensor(
                env, FloatBuffer.wrap(inputData), shape);

        OrtSession.Result output = session.run(
                Collections.singletonMap(INPUT_NAME, inputTensor));

        float[] logits = extractLogits(output);

        inputTensor.close();
        output.close();

        float[] probs = softmax(logits);

        float realPercent = probs[0] * 100f;
        float aiPercent   = probs[1] * 100f;

        return new AnalysisResult(
                realPercent, aiPercent, "ONNX_EfficientNetB0",
                fftFeats.highFreqRatio,
                fftFeats.spectralFlatness,
                fftFeats.peakToAvgRatio
        );
    }

    public void release() {
        try { if (session != null) session.close(); } catch (Exception ignored) {}
        try { if (env     != null) env.close();     } catch (Exception ignored) {}
    }

    private float[] buildInputTensor(Bitmap bmp) {
        int h = bmp.getHeight(), w = bmp.getWidth();
        int[] pixels = new int[h * w];
        bmp.getPixels(pixels, 0, w, 0, 0, w, h);

        int planeSize = h * w;
        float[] tensor = new float[3 * planeSize];

        for (int i = 0; i < planeSize; i++) {
            int px = pixels[i];
            float r = ((px >> 16) & 0xFF) / 255f;
            float g = ((px >>  8) & 0xFF) / 255f;
            float b = ( px        & 0xFF) / 255f;

            tensor[i]                 = (r - MEAN[0]) / STD[0];
            tensor[i + planeSize]     = (g - MEAN[1]) / STD[1];
            tensor[i + 2 * planeSize] = (b - MEAN[2]) / STD[2];
        }
        return tensor;
    }

    private float[] extractLogits(OrtSession.Result output) throws Exception {
        Object raw = output.get(OUTPUT_NAME)
                .orElseThrow(() -> new Exception(
                        "Output '" + OUTPUT_NAME + "' non trovato nel modello. "
                                + "Verifica il nome con Netron."))
                .getValue();

        if (raw instanceof float[][]) {
            return ((float[][]) raw)[0];   // shape [1, 2] → prendi batch 0
        } else if (raw instanceof float[]) {
            return (float[]) raw;           // shape [2] già flat
        } else {
            throw new Exception("Formato output inatteso: " + raw.getClass().getName());
        }
    }

    private float[] softmax(float[] logits) {
        float max = logits[0];
        for (float v : logits) if (v > max) max = v;
        float sum = 0f;
        float[] exp = new float[logits.length];
        for (int i = 0; i < logits.length; i++) {
            exp[i] = (float) Math.exp(logits[i] - max);
            sum += exp[i];
        }
        for (int i = 0; i < exp.length; i++) exp[i] /= sum;
        return exp;
    }

    private byte[] readAsset(Context ctx, String path) throws Exception {
        try (InputStream is = ctx.getAssets().open(path)) {
            byte[] buf = new byte[is.available()];
            int read = 0, total = buf.length;
            while (read < total) {
                int n = is.read(buf, read, total - read);
                if (n < 0) break;
                read += n;
            }
            return buf;
        }
    }
}