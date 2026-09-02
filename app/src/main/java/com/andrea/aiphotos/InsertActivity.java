package com.andrea.aiphotos;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.security.Permission;
import java.util.Map;
import java.util.function.Predicate;

public class InsertActivity extends BaseActivity {

    private ImageView imgPreview;

    private ActivityResultLauncher<Intent> galleryLauncher;
    private ActivityResultLauncher<String[]> permissionLauncher;
    private Uri imgUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Button btnInsert;
        Button btnStartCheck;
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_insert);

        imgPreview = findViewById(R.id.imgPreview);

        galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if(result.getResultCode() == Activity.RESULT_OK && result.getData() != null){
                    imgUri = result.getData().getData();
                    if(imgUri != null) imgPreview.setImageURI(imgUri);
                }
            }
        );

        permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            this::handlePermissionAccess
        );
        btnInsert = findViewById(R.id.btnInsert);
        btnInsert.setOnClickListener(v -> checkPermission());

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
        if (evaluateAccess()) openGallery();
        else permissionLauncher.launch(getPermission());
    }

    @NonNull
    private static String[] getPermission() {
        String[] permission;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE){
            permission = new String[]{
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            };
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.TIRAMISU){
            permission = new String[]{Manifest.permission.READ_MEDIA_IMAGES};
        } else permission = new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
        return permission;
    }

    private void handlePermissionAccess(Map<String, Boolean> result){
        boolean perms = evaluateAccess();
        if(perms) openGallery();
        else Toast.makeText(this, "Permesso negato", Toast.LENGTH_SHORT).show();
    }

    private boolean evaluateAccess(){
        boolean full = false;
        boolean partial = false;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE){
            full = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED;
            partial = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED;
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.TIRAMISU){
            full = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED;
        } else full = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;

        return full || partial;
    }

    @SuppressLint("IntentReset")
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        String[] mimetypes = {"image/jpeg", "image/png"};
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimetypes);
        galleryLauncher.launch(intent);
    }
}