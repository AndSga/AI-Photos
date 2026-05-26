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
import androidx.lifecycle.Observer;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.andrea.aiphotos.utils.ImageAnalyzerWorker;

import java.io.File;

public class CheckActivity extends AppCompatActivity {

    private ImageView fftView;
    private TextView classificationTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_check);

        fftView = findViewById(R.id.fftView);

        String imageUri = getIntent().getStringExtra("uri");
        String modelPath = getFilesDir() + "/modello.onnx";

        controllaDatiNotifica(getIntent());
        avviaAnalisiSfondo(imageUri, modelPath);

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

    private void avviaAnalisiSfondo(String imageUri, String modelPath) {
        // 1. Prepariamo i dati di input per il Worker
        Data inputData = new Data.Builder()
                .putString("IMAGE_URI", imageUri)
                .putString("MODEL_PATH", modelPath)
                .build();

        // 2. Creiamo la richiesta di lavoro singolo
        OneTimeWorkRequest analysisRequest = new OneTimeWorkRequest.Builder(ImageAnalyzerWorker.class)
                .setInputData(inputData)
                .build();

        // 3. Lanciamo il Worker in background
        WorkManager workManager = WorkManager.getInstance(this);
        workManager.enqueue(analysisRequest);

        // SCENARIO B: L'utente è rimasto dentro questa Activity a fissare lo schermo?
        // Rimaniamo in ascolto: appena lo stato diventa SUCCEEDED, aggiorniamo la UI all'istante
        workManager.getWorkInfoByIdLiveData(analysisRequest.getId())
                .observe(this, new Observer<WorkInfo>() {
                    @Override
                    public void onChanged(WorkInfo workInfo) {
                        if (workInfo != null && workInfo.getState() == WorkInfo.State.SUCCEEDED) {
                            // Il calcolo è finito! Aggiorniamo la schermata in automatico
                            Data result = workInfo.getOutputData();

                            float realProb = result.getFloat("REAL", 0.0f);
                            float aiProb = result.getFloat("AI", 0.0f);

                            String stringaPercentuali = String.format("Reale: %.1f%% | Generata da AI: %.1f%%", realProb, aiProb);
                            String esito = (aiProb > realProb) ? "FAKE - AI" : "REALE";
                            String testoFinale = stringaPercentuali + "\nEsito: " + esito;
                            classificationTextView = findViewById(R.id.classification);
                            classificationTextView.setText(testoFinale);
                            mostraRisultatiA_Schermo();
                        }
                    }
                });
    }

    /**
     * Questo metodo si attiva se l'app è già aperta in background e l'utente clicca la notifica
     */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent); // Aggiorna l'intent con i nuovi dati della notifica
        controllaDatiNotifica(intent);
    }

    /**
     * Verifica se l'intent contiene la chiave speciale passata dalla notifica
     */
    private void controllaDatiNotifica(Intent intent) {
        if (intent != null && intent.hasExtra("AVVIATO_DA_NOTIFICA")) {
            // L'utente ha cliccato la notifica dallo sfondo: mostriamo i risultati calcolati
            mostraRisultatiA_Schermo();
        }
    }

    /**
     * Recupera l'immagine PNG e le stringhe dell'esito per aggiornare i componenti grafici
     */
    private void mostraRisultatiA_Schermo() {
        File file = new File(getCacheDir(), "fft_output.png");
        if (file.exists()) {
            Bitmap fftBitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
            fftView.setImageBitmap(fftBitmap);
        }
    }
}