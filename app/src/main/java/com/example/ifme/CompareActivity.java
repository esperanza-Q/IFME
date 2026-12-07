package com.example.ifme;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.ifme.ai.AiHttp;
import com.example.ifme.ai.AiResult;
import com.example.ifme.ai.CompareSummaryDto;
import com.example.ifme.ai.CompareSummaryRepository;
import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.NodeEntity;
import com.example.ifme.data.RetrospectEntity;
import com.example.ifme.data.WorldDao;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 비교하기 화면
 * 탭 0: 예상 vs 현실 (내가 고른 노드의 예상 / 그 노드의 회고)
 * 탭 1: 현실 vs 평행세계 (내가 고른 노드의 회고 / 고르지 않은 노드의 예상)
 */
public class CompareActivity extends AppCompatActivity {

    public static final String EXTRA_CHOSEN_NODE_ID = "chosenNodeId"; // long: 내가 선택한 노드
    public static final String EXTRA_OTHER_NODE_ID = "otherNodeId";   // long: 고르지 않은 형제 노드 (없으면 -1)

    /** '트리로 돌아가기'를 눌렀을 때 돌려주는 결과 코드. 노드 선택 화면도 같이 닫고 트리로 돌아감. */
    public static final int RESULT_BACK_TO_TREE = RESULT_FIRST_USER + 1;

    private int currentTab = TAB_EXPECT;

    private static final int TAB_EXPECT = 0;
    private static final int TAB_PARALLEL = 1;

    private TextView tabExpect, tabParallel;
    private View cardLeft, cardRight;
    private TextView vennTitle, vennLeftOnly, vennBoth, vennRightOnly;
    private TextView legendLeft, legendRight;

    // 화면에 보여줄 데이터
    private String chosenNodeName, otherNodeName;
    private List<String> expectGood, expectBad, expectValues; // 선택 노드의 예상
    private int expectSatisfaction;
    private List<String> realGood, realBad, realValues; // 선택 노드의 회고
    private int realSatisfaction;
    private List<String> parallelGood, parallelBad, parallelValues; // 미선택 노드의 예상
    private int parallelSatisfaction;
    private List<String> parallelRealGood, parallelRealBad;

    private volatile boolean screenClosed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_compare);

        // 검은 바탕이라 상태바, 내비게이션 바 아이콘을 흰색으로
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightNavigationBars(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
        }

        // 상태바, 내비게이션 바와 겹치지 않게 여백
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.compareRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        tabExpect = findViewById(R.id.compareTabExpect);
        tabParallel = findViewById(R.id.compareTabParallel);
        cardLeft = findViewById(R.id.compareCardLeft);
        cardRight = findViewById(R.id.compareCardRight);
        vennTitle = findViewById(R.id.compareVennTitle);
        vennLeftOnly = findViewById(R.id.compareVennLeftOnly);
        vennBoth = findViewById(R.id.compareVennBoth);
        vennRightOnly = findViewById(R.id.compareVennRightOnly);
        legendLeft = findViewById(R.id.compareLegendLeft);
        legendRight = findViewById(R.id.compareLegendRight);

        findViewById(R.id.compareBtnBack).setOnClickListener(v -> finish());
        findViewById(R.id.compareBtnBackToTree).setOnClickListener(v -> {
            setResult(RESULT_BACK_TO_TREE);
            finish();
        });

        tabExpect.setOnClickListener(v -> showTab(TAB_EXPECT));
        tabParallel.setOnClickListener(v -> showTab(TAB_PARALLEL));

        long chosenId = getIntent().getLongExtra(EXTRA_CHOSEN_NODE_ID, -1);
        if (chosenId == -1) {
            loadDummyData();
            showTab(TAB_EXPECT);
        } else {
            loadFromDb(chosenId, getIntent().getLongExtra(EXTRA_OTHER_NODE_ID, -1));
        }
    }
    private void loadFromDb(long chosenId, long otherId) {
        AppDatabase.IO.execute(() -> {
            WorldDao dao = AppDatabase.get(getApplicationContext()).worldDao();
            NodeEntity chosen = dao.getNode(chosenId);
            RetrospectEntity retro = dao.getRetrospect(chosenId);
            NodeEntity other = otherId == -1 ? null : dao.getNode(otherId);

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (chosen == null || retro == null) {
                    Toast.makeText(this, "비교할 회고를 찾을 수 없어요.", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                chosenNodeName = chosen.title;
                expectGood = lines(chosen.expect);
                expectBad = lines(chosen.worry);
                expectValues = new ArrayList<>(chosen.values);
                expectSatisfaction = chosen.satisfaction;

                realGood = lines(retro.gain);
                realBad = lines(retro.hardship);
                parallelRealGood = realGood;
                parallelRealBad = realBad;
                realValues = new ArrayList<>(retro.values);
                realSatisfaction = retro.satisfaction;

                if (other != null) {
                    otherNodeName = other.title;
                    parallelGood = lines(other.expect);
                    parallelBad = lines(other.worry);
                    parallelValues = new ArrayList<>(other.values);
                    parallelSatisfaction = other.satisfaction;
                } else {
                    otherNodeName = "";
                    parallelGood = new ArrayList<>();
                    parallelBad = new ArrayList<>();
                    parallelValues = new ArrayList<>();
                    parallelSatisfaction = 0;
                    tabParallel.setEnabled(false);
                    tabParallel.setAlpha(0.4f);
                }
                showTab(currentTab);
                requestAiSummary(chosenId);
            });
        });
    }

    private void requestAiSummary(long chosenId) {
        AiHttp.NETWORK.execute(() -> {
            AiResult<CompareSummaryDto.Response> result;
            try {
                result = CompareSummaryRepository.loadForCompare(getApplicationContext(), chosenId);
            } catch (Exception e) {
                Log.w("CompareSummary", "AI 요약 처리 중 오류, DB 문장으로 표시", e);
                return;
            }
            if (result == null || !result.isSuccess() || screenClosed) return;
            CompareSummaryDto.Response body = result.body;
            runOnUiThread(() -> {
                if (screenClosed || isFinishing() || isDestroyed()) return;
                applyAiSummary(body);
            });
        });
    }

    private void applyAiSummary(CompareSummaryDto.Response body) {
        if (body.expectVsReal != null) {
            if (body.expectVsReal.expect != null) {
                expectGood = body.expectVsReal.expect.goodOrEmpty();
                expectBad = body.expectVsReal.expect.badOrEmpty();
            }
            if (body.expectVsReal.real != null) {
                realGood = body.expectVsReal.real.goodOrEmpty();
                realBad = body.expectVsReal.real.badOrEmpty();
            }
        }
        if (body.parallel != null) {
            if (body.parallel.real != null) {
                parallelRealGood = body.parallel.real.goodOrEmpty();
                parallelRealBad = body.parallel.real.badOrEmpty();
            }
            if (body.parallel.parallel != null) {
                parallelGood = body.parallel.parallel.goodOrEmpty();
                parallelBad = body.parallel.parallel.badOrEmpty();
            }
        }
        showTab(currentTab);
    }

    @Override
    protected void onDestroy() {
        screenClosed = true;
        super.onDestroy();
    }
    static List<String> lines(String text) {
        List<String> result = new ArrayList<>();
        if (text == null) return result;
        for (String line : text.split("\\r?\\n")) {
            String t = line.trim();
            if (t.length() > 0) result.add(t);
        }
        return result;
    }

    private void showTab(int tab) {
        if (expectGood == null) return;
        currentTab = tab;
        boolean isExpect = (tab == TAB_EXPECT);

        tabExpect.setBackgroundResource(isExpect ? R.drawable.bg_compare_tab_selected_left : 0);
        tabParallel.setBackgroundResource(isExpect ? 0 : R.drawable.bg_compare_tab_selected_right);
        tabExpect.setTextColor(isExpect ? 0xFFFFFFFF : 0xFF8F96F2);
        tabParallel.setTextColor(isExpect ? 0xFF8F96F2 : 0xFFFFFFFF);

        if (isExpect) {
            CompareCardHelper.bind(cardLeft, chosenNodeName, "예상",
                    expectGood, expectBad, expectSatisfaction);
            CompareCardHelper.bind(cardRight, chosenNodeName, "현실",
                    realGood, realBad, realSatisfaction);
            vennTitle.setText("지향 가치 vs 실제 가치");
            legendLeft.setText("지향 가치");
            legendRight.setText("실제로 얻은 가치");
            fillVenn(expectValues, realValues);
        } else {
            CompareCardHelper.bind(cardLeft, chosenNodeName, "현실",
                    parallelRealGood, parallelRealBad, realSatisfaction);
            CompareCardHelper.bind(cardRight, otherNodeName, "평행세계",
                    parallelGood, parallelBad, parallelSatisfaction);
            vennTitle.setText("현실 가치 vs 평행세계 가치");
            legendLeft.setText("현실 가치");
            legendRight.setText("평행세계 가치");
            fillVenn(realValues, parallelValues);
        }
    }

    private void fillVenn(List<String> left, List<String> right) {
        List<String> leftOnly = new ArrayList<>();
        List<String> both = new ArrayList<>();
        List<String> rightOnly = new ArrayList<>();

        for (String value : left) {
            if (right.contains(value)) both.add(value);
            else leftOnly.add(value);
        }
        for (String value : right) {
            if (!left.contains(value)) rightOnly.add(value);
        }

        vennLeftOnly.setText(TextUtils.join("\n", leftOnly));
        vennBoth.setText(TextUtils.join("\n", both));
        vennRightOnly.setText(TextUtils.join("\n", rightOnly));
    }

    private void loadDummyData() {
        chosenNodeName = "취업하기";
        otherNodeName = "대학원가기";

        expectGood = Arrays.asList("빠른 수입 시작", "취업 불안 해소", "빠르게 경제적 독립", "어쩌구");
        expectBad = Arrays.asList("초봉 낮을 수 있음", "진로 탐색 부족", "적성 확인 부족", "저쩌구");
        expectValues = Arrays.asList("전문성", "안정성", "도전");
        expectSatisfaction = 7;

        realGood = Arrays.asList("취업 불안 해소", "빠른 수입 시작", "빠르게 경제적 독립", "어쩌구");
        realBad = Arrays.asList("초봉 낮을 수 있음", "진로 탐색 부족", "적성 확인 부족", "저쩌구");
        realValues = Arrays.asList("안정성", "도전");
        realSatisfaction = 7;
        parallelRealGood = realGood;
        parallelRealBad = realBad;

        parallelGood = Arrays.asList("빠르게 경제적 독립", "빠른 수입 시작", "취업 불안 해소", "어쩌구");
        parallelBad = Arrays.asList("초봉 낮을 수 있음", "진로 탐색 부족", "적성 확인 부족", "저쩌구");
        parallelValues = Arrays.asList("성장", "자유", "의미");
        parallelSatisfaction = 7;
    }
}
