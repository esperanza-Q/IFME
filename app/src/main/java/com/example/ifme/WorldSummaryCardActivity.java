package com.example.ifme;

import android.os.Build;
import android.os.Bundle;
import android.util.Log;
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

import com.google.android.material.snackbar.Snackbar;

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
            ((TextView) findViewById(R.id.tv_world_title)).setText("");
            loadSummary(worldId);
        }
    }

    private void loadSummary(long worldId) {
        NET_IO.execute(() -> {
            WorldDao dao;
            WorldSummaryEntity saved;
            try {
                dao = AppDatabase.get(getApplicationContext()).worldDao();
                saved = dao.getWorldSummary(worldId);
                // 예전에 저장된 로컬 요약("기대: ... 실제: ...")은 지우고 AI로 다시 만듦
                if (saved != null && saved.expectBody != null && saved.expectBody.startsWith("기대: ")) {
                    dao.deleteWorldSummary(worldId);
                    saved = null;
                }
            } catch (Exception e) {
                Log.e("WorldSummary", "DB read failed, worldId=" + worldId, e);
                runOnUiThread(() -> {
                    Toast.makeText(this, "요약 카드를 불러오지 못했어요.", Toast.LENGTH_SHORT).show();
                    finish();
                });
                return;
            }

            if (saved != null) {
                showCard(saved);
                return;
            }

            WorldSummaryEntity loadingCard = SummaryCardGenerator.createBase(dao, worldId);
            if (loadingCard == null) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "월드 정보를 찾을 수 없어요.", Toast.LENGTH_SHORT).show();
                    finish();
                });
                return;
            }
            SummaryCardGenerator.fillLoading(loadingCard);
            showCard(loadingCard);

            WorldSummaryEntity result = SummaryCardGenerator.createBase(dao, worldId);
            String error = SummaryCardGenerator.applyAiSummary(dao, result, worldId);
            if (error == null) {
                showCard(result);
            } else {
                showError(worldId, result, error);
            }
        });
    }

    private void showCard(WorldSummaryEntity s) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            ((TextView) findViewById(R.id.tv_world_title)).setText(s.worldTitle);
            pager.setAdapter(new SummaryCardAdapter(s));
        });
    }

    private void showError(long worldId, WorldSummaryEntity card, String message) {
        SummaryCardGenerator.fillError(card, message);
        showCard(card);
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            Snackbar bar = Snackbar.make(findViewById(R.id.worldSummaryRoot), message, Snackbar.LENGTH_INDEFINITE);
            if (!SummaryCardGenerator.MSG_NO_RETRO.equals(message)) {
                bar.setAction("다시 시도", v -> loadSummary(worldId));
            }
            bar.show();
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
