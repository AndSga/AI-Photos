package com.andrea.aiphotos;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import androidx.appcompat.widget.Toolbar;

import androidx.activity.EdgeToEdge;
import androidx.annotation.LayoutRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class BaseActivity extends AppCompatActivity {

    protected Toolbar baseToolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
    }

    @Override
    public void setContentView(@LayoutRes int layoutResID) {
        View baseView = getLayoutInflater().inflate(R.layout.activity_base, null);
        ViewGroup contentFrame = baseView.findViewById(R.id.content_container);

        getLayoutInflater().inflate(layoutResID, contentFrame, true);

        super.setContentView(baseView);

        initToolbar(baseView);

        applyWindowInsets(baseView);
    }

    private void applyWindowInsets(View targetView) {
        if (targetView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(targetView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }
    }

    public void initToolbar(View baseView){
        baseToolbar = baseView.findViewById(R.id.base_toolbar);
        if (baseToolbar != null) {
            setSupportActionBar(baseToolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayShowTitleEnabled(false);
            }
        }
    }
}