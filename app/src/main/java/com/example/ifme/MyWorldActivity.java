package com.example.ifme;

import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MyWorldActivity extends AppCompatActivity {

    private TextView tvTabOngoing;
    private TextView tvTabFinished;
    private final WorldAdapter adapter = new WorldAdapter();

    // 임시 더미 데이터 (나중에 실제 데이터로 교체)
    private final List<WorldItem> allWorlds = Arrays.asList(
            // 진행 중인 세계
            new WorldItem("내 진로 세계", "2026.08.20", "대학원 진학 vs 취업", 64, 3, false),
            new WorldItem("이직 세계", "2026.06.10", "지금 회사 남기 vs 이직하기", 32, 5, false),
            new WorldItem("내 집 마련 세계", "2026.09.15", "전세 vs 월세", 18, 2, false),
            new WorldItem("유학 세계", "2026.11.01", "해외 유학 vs 국내 진학", 8, 1, false),
            new WorldItem("창업 세계", "2026.11.20", "창업 도전 vs 안정적인 직장", 4, 0, false),

            // 종료된 세계
            new WorldItem("전공 선택 세계", "2026.01.05", "복수전공 vs 전공 심화", 24, 6, true),
            new WorldItem("자취 세계", "2026.03.02", "자취하기 vs 통학하기", 12, 4, true)
    );
    private final List<WorldItem> finishedWorlds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_myworld);
        FooterHelper.setup(this, FooterHelper.TAB_WORLD);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
        }
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(true);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.myworldRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tvTabOngoing = findViewById(R.id.tv_tab_ongoing);
        tvTabFinished = findViewById(R.id.tv_tab_finished);

        RecyclerView rvWorld = findViewById(R.id.rv_world);
        rvWorld.setLayoutManager(new LinearLayoutManager(this));
        rvWorld.setAdapter(adapter);

        tvTabOngoing.setOnClickListener(v -> selectTab(true));
        tvTabFinished.setOnClickListener(v -> selectTab(false));

        selectTab(true);
    }

    private void selectTab(boolean ongoing) {
        tvTabOngoing.setSelected(ongoing);
        tvTabFinished.setSelected(!ongoing);

        List<WorldItem> filtered = new ArrayList<>();
        for (WorldItem item : allWorlds) {
            if (item.isFinished() != ongoing) {
                filtered.add(item);
            }
        }
        adapter.setItems(filtered);
    }

}