package com.example.ifme;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class WorldResultActivity extends AppCompatActivity {

    private static final int TAB_EXPECT = 0;    // 예상 vs 현실
    private static final int TAB_PARALLEL = 1;  // 현실 vs 평행세계

    private View tabExpect;
    private View tabParallel;

    // 임시 더미 데이터 (나중에 Intent로 받은 실제 데이터로 교체)
    // [탭][0: 왼쪽, 1: 오른쪽]
    private final String[][] labels = {
            {"예상", "현실"},
            {"현실", "평행세계"}
    };
    private final String[][] performance = {
            {"취업 후 경제적으로 안정되고 원하는 분야에서 경력을 쌓을 수 있을 것이라 기대했다.",
                    "실제로는 첫 직장에 적응하며 업무 역량을 키웠지만, 기대했던 만큼의 성취감을 느끼지는 못했다."},
            {"경제적 독립과 실무 경험 축적을 했다!",
                    "관심 분야의 전문성 강화 및 연구 경험 축적을 쌓음~"}
    };
    private final String[][] problem = {
            {"새로운 환경에 대한 적응과 업무 부담이 있을 듯",
                    "잦은 야근과 개인 시간 부족했다 ㅜㅜ"},
            {"업무 스트레스와 일상생활의 균형 부족...",
                    "경제적 부담과 불확실한 진로가 걱정된 듯 하다"}
    };
    private final int[][] satisfaction = {
            {6, 8},
            {8, 7}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_world_result);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
        }
        // 어두운 배경이라 상태바, 내비게이션 바 아이콘은 흰색
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.worldResultRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_home).setOnClickListener(v -> goHome());

        bindSummary();

        tabExpect = findViewById(R.id.tab_expect);
        tabParallel = findViewById(R.id.tab_parallel);
        tabExpect.setOnClickListener(v -> showTab(TAB_EXPECT));
        tabParallel.setOnClickListener(v -> showTab(TAB_PARALLEL));

        showTab(TAB_EXPECT);
    }

    // 위쪽 제목과 요약 카드 (탭과 상관없이 고정)
    private void bindSummary() {
        ((TextView) findViewById(R.id.tv_world_title)).setText("어쩌고저쩌고세계");
        ((TextView) findViewById(R.id.tv_main_node)).setText(mainNodeText("취업하기", "대학원 진학"));
        ((TextView) findViewById(R.id.tv_months)).setText(numberWithUnit(9, "개월"));
        ((TextView) findViewById(R.id.tv_node_count)).setText(numberWithUnit(62, "개"));
        ((TextView) findViewById(R.id.tv_retro_count)).setText(numberWithUnit(16, "개"));
    }

    // 탭을 바꾸면 밑줄과 아래 내용이 같이 바뀜
    private void showTab(int tab) {
        tabExpect.setSelected(tab == TAB_EXPECT);
        tabParallel.setSelected(tab == TAB_PARALLEL);

        bindRow(R.id.row_perf_1, labels[tab][0], performance[tab][0]);
        bindRow(R.id.row_perf_2, labels[tab][1], performance[tab][1]);
        bindRow(R.id.row_problem_1, labels[tab][0], problem[tab][0]);
        bindRow(R.id.row_problem_2, labels[tab][1], problem[tab][1]);
        bindScore(R.id.row_score,
                labels[tab][0], satisfaction[tab][0],
                labels[tab][1], satisfaction[tab][1]);
    }

    // "예상" 이름표 + 말풍선 한 줄
    private void bindRow(int rowId, String label, String text) {
        View row = findViewById(rowId);
        ((TextView) row.findViewById(R.id.tv_label)).setText(label);
        ((TextView) row.findViewById(R.id.tv_text)).setText(text);
    }

    // "예상 6   현실 8" 한 줄
    private void bindScore(int rowId, String label1, int value1, String label2, int value2) {
        View row = findViewById(rowId);
        ((TextView) row.findViewById(R.id.tv_label_1)).setText(label1);
        ((TextView) row.findViewById(R.id.tv_value_1)).setText(String.valueOf(value1));
        ((TextView) row.findViewById(R.id.tv_label_2)).setText(label2);
        ((TextView) row.findViewById(R.id.tv_value_2)).setText(String.valueOf(value2));
    }

    // "취업하기 vs 대학원 진학": 앞의 선택지만 파란색
    private CharSequence mainNodeText(String chosen, String other) {
        SpannableStringBuilder sb = new SpannableStringBuilder(chosen);
        sb.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.primary_blue)),
                0, chosen.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(" vs ").append(other);
        return sb;
    }

    // "9 개월": 숫자만 파란색
    private CharSequence numberWithUnit(int number, String unit) {
        String num = String.valueOf(number);
        SpannableStringBuilder sb = new SpannableStringBuilder(num);
        sb.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.primary_blue)),
                0, num.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(" ").append(unit);
        return sb;
    }

    private void goHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}
