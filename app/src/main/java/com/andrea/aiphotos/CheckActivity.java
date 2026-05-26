package com.andrea.aiphotos;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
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

public class CheckActivity extends AppCompatActivity {

    private ImageView fftView;
    private TextView classificationTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_check);

        fftView = findViewById(R.id.fftView);
        classificationTextView = findViewById(R.id.classification);

        String imageUri = getIntent().getStringExtra("uri");
        OnnxClassifier onnx = null;
        try {
            onnx = new OnnxClassifier(this, "models/EfficientNet-B0.onnx");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        ImageAnalyzer analyzer = new ImageAnalyzer(this, CheckActivity.class, onnx);

        Bitmap bitmap = null;
        try {
            if (imageUri != null) {
                Uri uri = Uri.parse(imageUri);
                bitmap = BitmapFactory.decodeStream(getContentResolver().openInputStream(uri));
            }
        } catch (Exception e) {
            Toast.makeText(this, "Errore caricamento immagine", Toast.LENGTH_SHORT).show();
        }

        analyzer.analyze(
                bitmap,
                fftResult -> FftRenderer.render(fftResult, fftView),
                classResult -> {
                    String textReal  = String.format("%.0f%% Reale", classResult.getRealPercent());
                    String textAi = String.format("%.0f%% AI", classResult.getAiPercent());
                    String esito = classResult.getAiPercent() > classResult.getRealPercent() ? "AI GENERATED" : "REAL PHOTO";

                    classificationTextView.setText(String.format("Esito: %s\n%s - %s", esito, textReal, textAi));
                }
        );

        Button button = findViewById(R.id.btnInsertNew);
        button.setOnClickListener(v -> {
            Intent intent = new Intent(this, InsertActivity.class);
            startActivity(intent);
            finish();
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}