package com.andrea.aiphotos;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class InsertActivity extends BaseActivity {

    private ImageView imgPreview;

    private ActivityResultLauncher<Intent> galleryLauncher;
    private ActivityResultLauncher<String> permissionLauncher;
    private Uri imgUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Button btnInsert;
        Button btnStartCheck;
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_insert);

        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if(granted) openGallery();
                    else Toast.makeText(this, "Permesso negato", Toast.LENGTH_SHORT).show();
                }
        );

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
            checkPermission();
        });

        boolean open = getIntent().getBooleanExtra("OPEN_GALLERY", false);
        if(open && savedInstanceState == null){
            checkPermission();
        }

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

    private void checkPermission(){
        String permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        if(ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED){
            openGallery();
        } else{
            permissionLauncher.launch(permission);
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        String[] mimetypes = {"image/jpeg", "image/png"};
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimetypes);
        galleryLauncher.launch(intent);
    }
}