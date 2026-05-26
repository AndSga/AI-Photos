package com.andrea.aiphotos;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class InsertActivity extends AppCompatActivity {

    private ImageView imgPreview;
    private Button btnInsert;
    private Button btnStartCheck;

    private ActivityResultLauncher<Intent> galleryLauncher;
    private Uri imgUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_insert);

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if(result.getResultCode() == Activity.RESULT_OK && result.getData() != null){
                        imgUri = result.getData().getData();
                        imgPreview = findViewById(R.id.imgPreview);
                        imgPreview.setImageURI(imgUri);
                    }
                }
        );

        btnInsert = findViewById(R.id.btnInsert);
        btnInsert.setOnClickListener(v -> {
            openGallery();
        });

        btnStartCheck = findViewById(R.id.btnStartCheck);
        btnStartCheck.setOnClickListener(v ->{
            if (imgUri != null) {
                Intent intent = new Intent(InsertActivity.this, CheckActivity.class);
                intent.putExtra("uri", imgUri.toString());
                startActivity(intent);
            } else {
                Toast.makeText(InsertActivity.this, "Please select an image first", Toast.LENGTH_SHORT).show();
            }
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        String[] mimetypes = {"image/jpeg", "image/png"};
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimetypes);
        galleryLauncher.launch(intent);
    }
}