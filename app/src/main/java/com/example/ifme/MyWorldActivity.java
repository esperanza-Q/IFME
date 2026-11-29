package com.example.ifme;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.WorldEntity;
import com.example.ifme.data.WorldWithNodeCount;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MyWorldActivity extends AppCompatActivity {

    private TextView tvTabOngoing;
    private TextView tvTabFinished;
    private RecyclerView rvWorld;
    private TextView tvEmpty;
    private final WorldAdapter adapter = new WorldAdapter();

    private final List<WorldItem> allWorlds = new ArrayList<>();
    private boolean showingOngoing = true;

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
        tvEmpty = findViewById(R.id.tv_empty);

        rvWorld = findViewById(R.id.rv_world);
        rvWorld.setLayoutManager(new LinearLayoutManager(this));
        rvWorld.setAdapter(adapter);

        adapter.setOnWorldClickListener(item -> {
            Intent intent = new Intent(this, TreeActivity.class);
            intent.putExtra(TreeActivity.EXTRA_WORLD_ID, item.getId());
            startActivity(intent);
        });

        tvTabOngoing.setOnClickListener(v -> selectTab(true));
        tvTabFinished.setOnClickListener(v -> selectTab(false));

        selectTab(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadWorlds();
    }

    private void loadWorlds() {
        AppDatabase.IO.execute(() -> {
            List<WorldWithNodeCount> rows = AppDatabase.get(getApplicationContext())
                    .worldDao()
                    .getWorldsWithNodeCount();

            List<WorldItem> items = new ArrayList<>();
            for (WorldWithNodeCount row : rows) {
                items.add(toItem(row));
            }

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                allWorlds.clear();
                allWorlds.addAll(items);
                selectTab(showingOngoing);
            });
        });
    }

    private WorldItem toItem(WorldWithNodeCount row) {
        WorldEntity w = row.world;
        String date = new SimpleDateFormat("yyyy.MM.dd", Locale.KOREA).format(new Date(w.createdAt));
        String subtitle = w.choice1 + " vs " + w.choice2;
        return new WorldItem(w.id, w.title, date, subtitle, row.nodeCount,
                monthsSince(w.createdAt), w.finished);
    }

    private int monthsSince(long createdAt) {
        Calendar start = Calendar.getInstance();
        start.setTimeInMillis(createdAt);
        Calendar now = Calendar.getInstance();

        int months = (now.get(Calendar.YEAR) - start.get(Calendar.YEAR)) * 12
                + (now.get(Calendar.MONTH) - start.get(Calendar.MONTH));
        if (now.get(Calendar.DAY_OF_MONTH) < start.get(Calendar.DAY_OF_MONTH)) {
            months--;
        }
        return Math.max(0, months);
    }

    private void selectTab(boolean ongoing) {
        showingOngoing = ongoing;
        tvTabOngoing.setSelected(ongoing);
        tvTabFinished.setSelected(!ongoing);

        List<WorldItem> filtered = new ArrayList<>();
        for (WorldItem item : allWorlds) {
            if (item.isFinished() != ongoing) {
                filtered.add(item);
            }
        }
        adapter.setItems(filtered);

        boolean empty = filtered.isEmpty();
        rvWorld.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        tvEmpty.setText(ongoing
                ? "아직 진행 중인 세계가 없어요.\n홈에서 새 세계를 만들어 보세요!"
                : "아직 종료된 세계가 없어요.");
    }

}
