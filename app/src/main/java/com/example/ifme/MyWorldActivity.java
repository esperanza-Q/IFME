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
    private final List<WorldItem> ongoingWorlds = Arrays.asList(
            new WorldItem("내 미래 세계", "2026.02.20", "대학원 가기 vs 취업 하기", 64, 4),
            new WorldItem("뭐 먹을까 세계", "2026.02.20", "치킨 먹기 vs 피자 먹기", 32, 7),
            new WorldItem("어디갈까 세계", "2026.02.20", "연남동 가기 vs 의정부 가기", 8, 1),
            new WorldItem("뭐 입을까 세계", "2026.02.20", "바지 입기 vs 치마 입기", 4, 0)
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

    private final List<WorldItem> allWorlds = new ArrayList<>();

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