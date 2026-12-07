package com.example.ifme;

import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.CompositePageTransformer;
import androidx.viewpager2.widget.MarginPageTransformer;
import androidx.viewpager2.widget.ViewPager2;

import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.WorldDao;
import com.example.ifme.data.WorldSummaryEntity;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WorldSummaryCardActivity extends AppCompatActivity {

    public static final String EXTRA_WORLD_ID = "worldId";

    private View[] dots;
    private ViewPager2 pager;

    private static final ExecutorService NET_IO = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_world_summary_card);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
        }
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.worldSummaryRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        setupPager();

        long worldId = getIntent().getLongExtra(EXTRA_WORLD_ID, -1);
        if (worldId == -1) {
            ((TextView) findViewById(R.id.tv_world_title)).setText("졸업 후 첫 커리어, 어디로 갈까");
            pager.setAdapter(new SummaryCardAdapter());
        } else {
            ((TextView) findViewById(R.id.tv_world_title)).setText("요약 만드는 중...");
            loadSummary(worldId);
        }
    }

    private void loadSummary(long worldId) {
        NET_IO.execute(() -> {
            WorldSummaryEntity summary;
            try {
                WorldDao dao = AppDatabase.get(getApplicationContext()).worldDao();
                summary = dao.getWorldSummary(worldId);
                if (summary == null) {
                    summary = SummaryCardGenerator.generateAndSave(dao, worldId);
                    if (summary != null && !SummaryCardGenerator.applyAiSummary(dao, summary, worldId)) {
                        dao.deleteWorldSummary(worldId);   // 화면에는 로컬 요약이 나오고, 저장은 안 함
                    }
                }
            } catch (Exception e) {
                summary = null;
            }
            WorldSummaryEntity loaded = summary;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (loaded == null) {
                    Toast.makeText(this, "요약 카드를 불러오지 못했어요.", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                ((TextView) findViewById(R.id.tv_world_title)).setText(loaded.worldTitle);
                pager.setAdapter(new SummaryCardAdapter(loaded));
            });
        });
    }

    private void setupPager() {
        pager = findViewById(R.id.pager_summary);
        pager.setOffscreenPageLimit(1);

        RecyclerView rv = (RecyclerView) pager.getChildAt(0);

        int cardWidthPx = SummaryCardAdapter.scaledPx(this, 340);
        int screenWidthPx = getResources().getDisplayMetrics().widthPixels;
        int side = Math.max(0, (screenWidthPx - cardWidthPx) / 2);
        ViewGroup.LayoutParams pagerLp = pager.getLayoutParams();
        pagerLp.height = SummaryCardAdapter.scaledPx(this, 557) + dp(32);
        pager.setLayoutParams(pagerLp);
        rv.setPadding(side, 0, side, 0);
        rv.setClipToPadding(false);
        pager.setClipChildren(false);
        CompositePageTransformer transformer = new CompositePageTransformer();
        transformer.addTransformer(new MarginPageTransformer(dp(20)));
        transformer.addTransformer((page, position) -> {
            float ratio = 1f - Math.min(1f, Math.abs(position));
            float scale = 0.9f + 0.1f * ratio;
            page.setScaleY(scale);
        });
        pager.setPageTransformer(transformer);

        dots = new View[]{findViewById(R.id.dot_1), findViewById(R.id.dot_2)};
        updateDots(0);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateDots(position);
            }
        });
    }

    private void updateDots(int selected) {
        for (int i = 0; i < dots.length; i++) {
            dots[i].setSelected(i == selected);
            ViewGroup.LayoutParams lp = dots[i].getLayoutParams();
            lp.width = dp(i == selected ? 28 : 6);
            dots[i].setLayoutParams(lp);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
