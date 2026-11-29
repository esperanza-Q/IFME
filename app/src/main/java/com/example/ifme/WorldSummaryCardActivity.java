package com.example.ifme;

import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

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

// 세계 요약 카드: 옆으로 넘기는 카드 두 장 (예상 vs 현실 / 취업하기 vs 대학원 진학하기)
public class WorldSummaryCardActivity extends AppCompatActivity {

    private View[] dots;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_world_summary_card);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
        }
        // 어두운 배경이라 상태바, 내비게이션 바 아이콘은 흰색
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
    }

    private void setupPager() {
        ViewPager2 pager = findViewById(R.id.pager_summary);
        pager.setAdapter(new SummaryCardAdapter());
        pager.setOffscreenPageLimit(1);

        // 양옆 카드가 살짝 보이게: 안쪽 RecyclerView 좌우에 여백을 주고 잘라내지 않음
        RecyclerView rv = (RecyclerView) pager.getChildAt(0);

        // 411 x 917 기준 카드 318 x 557: 좌우 여백은 (411 - 318) / 2, 높이는 557 + 위아래 여백 16dp x 2
        int cardWidthPx = SummaryCardAdapter.scaledPx(this, 340);
        int screenWidthPx = getResources().getDisplayMetrics().widthPixels;
        int side = Math.max(0, (screenWidthPx - cardWidthPx) / 2);
        ViewGroup.LayoutParams pagerLp = pager.getLayoutParams();
        pagerLp.height = SummaryCardAdapter.scaledPx(this, 557) + dp(32);
        pager.setLayoutParams(pagerLp);
        rv.setPadding(side, 0, side, 0);
        rv.setClipToPadding(false);
        pager.setClipChildren(false);
        // 카드 사이 간격 + 옆 카드는 작게, 가운데로 올수록 원래 크기로
        CompositePageTransformer transformer = new CompositePageTransformer();
        transformer.addTransformer(new MarginPageTransformer(dp(20)));
        transformer.addTransformer((page, position) -> {
            // position: 가운데 0, 왼쪽 -1, 오른쪽 1
            float ratio = 1f - Math.min(1f, Math.abs(position));
            float scale = 0.9f + 0.1f * ratio;  // 옆 카드 90%, 가운데 100%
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

    // 선택된 페이지의 점은 길쭉하게, 나머지는 동그랗게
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
