package com.example.friendzy.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.friendzy.R;
import com.example.friendzy.utils.LocaleHelper;
import com.example.friendzy.utils.SampleDataGenerator;

/**
 * Activity để insert dữ liệu mẫu vào Firestore
 * Có thể gọi từ MainActivity hoặc từ một button debug
 */
public class SampleDataActivity extends AppCompatActivity {
    
    private Button btnGenerateData;
    private Button btnClearData;
    private TextView tvStatus;
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sample_data);
        
        initViews();
        setupListeners();
    }
    
    private void initViews() {
        btnGenerateData = findViewById(R.id.btnGenerateData);
        btnClearData = findViewById(R.id.btnClearData);
        tvStatus = findViewById(R.id.tvStatus);
    }
    
    private void setupListeners() {
        btnGenerateData.setOnClickListener(v -> {
            tvStatus.setText("Đang tạo dữ liệu mẫu...");
            btnGenerateData.setEnabled(false);
            btnClearData.setEnabled(false);
            
            SampleDataGenerator.generateAllSampleData()
                    .addOnSuccessListener(aVoid -> {
                        tvStatus.setText("Đã tạo dữ liệu mẫu thành công!");
                        Toast.makeText(this, "Dữ liệu mẫu đã được tạo thành công!", Toast.LENGTH_LONG).show();
                        btnGenerateData.setEnabled(true);
                        btnClearData.setEnabled(true);
                    })
                    .addOnFailureListener(e -> {
                        tvStatus.setText("Lỗi: " + e.getMessage());
                        Toast.makeText(this, "Lỗi khi tạo dữ liệu: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        btnGenerateData.setEnabled(true);
                        btnClearData.setEnabled(true);
                    });
        });
        
        btnClearData.setOnClickListener(v -> {
            tvStatus.setText("Đang xóa dữ liệu mẫu...");
            btnGenerateData.setEnabled(false);
            btnClearData.setEnabled(false);
            
            SampleDataGenerator.clearAllSampleData()
                    .addOnSuccessListener(aVoid -> {
                        tvStatus.setText("Đã xóa dữ liệu mẫu thành công!");
                        Toast.makeText(this, "Dữ liệu mẫu đã được xóa!", Toast.LENGTH_SHORT).show();
                        btnGenerateData.setEnabled(true);
                        btnClearData.setEnabled(true);
                    })
                    .addOnFailureListener(e -> {
                        tvStatus.setText("Lỗi: " + e.getMessage());
                        Toast.makeText(this, "Lỗi khi xóa dữ liệu: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        btnGenerateData.setEnabled(true);
                        btnClearData.setEnabled(true);
                    });
        });
    }
}

