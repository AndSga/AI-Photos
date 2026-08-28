package com.andrea.aiphotos;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import androidx.exifinterface.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.andrea.aiphotos.utils.FftRenderer;
import com.andrea.aiphotos.utils.ImageAnalyzer;
import com.andrea.aiphotos.utils.OnnxClassifier;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class CheckActivity extends BaseActivity {

    private static final String MODEL_ASSET_PATH = "models/EfficientNet-B0.onnx";
    private ImageAnalyzer analyzer;

    private static final String TAG = "CheckActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ImageView fftView;
        TextView classificationTextView;
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_check);

        fftView = findViewById(R.id.fftView);
        classificationTextView = findViewById(R.id.classification);

        // Modello ONNX opzionale: se manca/non carica, si procede solo con la FFT
        OnnxClassifier onnx = null;
        try {
            onnx = new OnnxClassifier(this, MODEL_ASSET_PATH);
        } catch (Exception e) {
            Log.e(TAG, "ONNX classifier", e);
            Toast.makeText(this, "Modello AI non disponibile: uso solo l'analisi spettrale", Toast.LENGTH_SHORT).show();
        }

        analyzer = new ImageAnalyzer(this, CheckActivity.class, onnx);

        String imageUri = getIntent().getStringExtra("uri");
        Bitmap bitmap = loadAndOrientBitmap(imageUri);

        if (bitmap == null) {
            Toast.makeText(this, "Errore caricamento immagine", Toast.LENGTH_SHORT).show();
        } else {
            final StringBuilder testoRisultato = new StringBuilder();

            analyzer.analyze(
                    bitmap,
                    fftResult -> FftRenderer.render(fftResult, fftView),
                    classResult -> {
                        String riga = String.format("%s - %.0f%% Reale - %.0f%% AI",
                                classResult.getMethod(), classResult.getRealPercent(), classResult.getAiPercent());

                        if(("FFT").equals(classResult.getMethod())){
                            String esito = classResult.getAiPercent() > classResult.getRealPercent() ? "AI Generated" : "REAL Photo";
                            testoRisultato.setLength(0);
                            testoRisultato.append("Esito: ").append(esito).append('\n').append(riga);
                        } else {
                            String esito = classResult.getAiPercent() > classResult.getRealPercent() ? "AI Generated" : "REAL Photo";
                            testoRisultato.append("\n\n\n(ausilio modello AI): \n Esito: ").append(esito).append('\n').append(riga);
                        }

                        classificationTextView.setText(testoRisultato.toString());
                    }
            );
        }

        Button button = findViewById(R.id.btnInsertNew);
        button.setOnClickListener(v -> {
            Intent intent = new Intent(this, InsertActivity.class);
            intent.putExtra("OPEN_GALLERY", true);
            startActivity(intent);
            finish();
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private Bitmap loadAndOrientBitmap(String imageUriString) {
        if (imageUriString == null) return null;
        Uri uri = Uri.parse(imageUriString);

        try (InputStream is = getContentResolver().openInputStream(uri)) {
            if (is == null) throw new IOException("Stream nullo per uri: " + uri);

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int n;
            while ((n = is.read(chunk)) != -1) buffer.write(chunk, 0, n);
            byte[] imageBytes = buffer.toByteArray();

            int rotationDegrees = readExifRotation(imageBytes);

            Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
            if (bitmap == null) return null;

            if (rotationDegrees != 0) {
                Matrix matrix = new Matrix();
                matrix.postRotate(rotationDegrees);
                Bitmap rotated = Bitmap.createBitmap(
                        bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
                bitmap.recycle();
                bitmap = rotated;
            }
            return bitmap;

        } catch (Exception | OutOfMemoryError e) {
            Log.w(TAG, "Impossibile leggere l'immagine selezionata", e);
            return null;
        }
    }

    private int readExifRotation(byte[] imageBytes){
        try {
            ExifInterface exif = new ExifInterface(new ByteArrayInputStream(imageBytes));
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:  return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
                default: return 0;
            }
        } catch (IOException e) {
            Log.e(TAG, "Exif Interface", e);
            return 0;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (analyzer != null) analyzer.release();
    }
}