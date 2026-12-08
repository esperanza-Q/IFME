package com.example.ifme;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import android.view.LayoutInflater;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.ifme.ai.LocalNetworkPermission;
import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.WorldEntity;
import com.example.ifme.data.WorldWithNodeCount;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int RECENT_WORLD_COUNT = 3;

    private final LocalNetworkPermission localNetworkPermission = LocalNetworkPermission.register(this);

    @Override
    protected void onResume() {
        super.onResume();
        loadRecentWorlds();
    }

    private void loadRecentWorlds() {
        AppDatabase.IO.execute(() -> {
            List<WorldWithNodeCount> rows = AppDatabase.get(getApplicationContext())
                    .worldDao()
                    .getRecentWorldsWithNodeCount(RECENT_WORLD_COUNT);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                showRecentWorlds(rows);
            });
        });
    }

    private void showRecentWorlds(List<WorldWithNodeCount> rows) {
        LinearLayout container = findViewById(R.id.layout_recent_worlds);
        container.removeAllViews();
        findViewById(R.id.tv_recent_empty).setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy.MM.dd", Locale.KOREA);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (WorldWithNodeCount row : rows) {
            WorldEntity world = row.world;
            View card = inflater.inflate(R.layout.item_home_world_card, container, false);
            ((TextView) card.findViewById(R.id.tv_home_world_title)).setText(world.title);
            ((TextView) card.findViewById(R.id.tv_home_world_date))
                    .setText(dateFormat.format(new Date(world.createdAt)));
            ((TextView) card.findViewById(R.id.tv_home_world_subtitle))
                    .setText(world.choice1 + " vs " + world.choice2);
            ((TextView) card.findViewById(R.id.tv_home_world_node_count))
                    .setText(row.nodeCount + "개");

            card.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, TreeActivity.class);
                intent.putExtra(TreeActivity.EXTRA_WORLD_ID, world.id);
                startActivity(intent);
            });
            container.addView(card);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        localNetworkPermission.requestIfNeeded();

        // 상단 상태바를 흰색 배경 + 어두운 아이콘으로 맞춤
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        // 1. 상단 'If : Me' 로고 그라데이션 (#151E43 -> #2F4291) 적용
        TextView tvLogo = findViewById(R.id.tv_home_logo);
        TextPaint paint = tvLogo.getPaint();
        float width = paint.measureText(tvLogo.getText().toString());
        Shader textShader = new LinearGradient(0, 0, width, tvLogo.getTextSize(),
                new int[]{
                        Color.parseColor("#151E43"),
                        Color.parseColor("#2F4291")
                }, null, Shader.TileMode.CLAMP);
        tvLogo.getPaint().setShader(textShader);

        // 2. 메인 질문 중 '갈림길' 부분만 포인트 컬러(#3652C0) 적용
        TextView tvHeadline = findViewById(R.id.tv_home_headline);
        String headlineText = "오늘은 어떤\n갈림길에 서 있나요?";
        SpannableString headlineSpan = new SpannableString(headlineText);
        int start = headlineText.indexOf("갈림길");
        headlineSpan.setSpan(
                new ForegroundColorSpan(Color.parseColor("#3652C0")),
                start,
                start + "갈림길".length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        tvHeadline.setText(headlineSpan);

        // 3. 서브 설명 문구 중 'If:Me' 부분 Bold 적용
        TextView tvDesc = findViewById(R.id.tv_create_desc);
        String descText = "고민 중인 두 가지 선택지로\nIf:Me와 평행세계를 시작해 보세요!";
        SpannableString descSpan = new SpannableString(descText);
        int descStart = descText.indexOf("If:Me");
        descSpan.setSpan(
                new StyleSpan(Typeface.BOLD),
                descStart,
                descStart + "If:Me".length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        tvDesc.setText(descSpan);

        // 4. '새 세계 만들기' 카드 클릭 이벤트
        LinearLayout cardCreateWorld = findViewById(R.id.card_create_world);
        cardCreateWorld.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, CreateWorldActivity.class);
                startActivity(intent);
            }
        });

        FooterHelper.setup(this, FooterHelper.TAB_HOME);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}