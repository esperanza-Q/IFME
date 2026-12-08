package com.example.ifme;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.NodeEntity;
import com.example.ifme.data.RetrospectEntity;
import com.example.ifme.data.WorldDao;
import com.example.ifme.data.WorldEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class WorldResultActivity extends AppCompatActivity {

    public static final String EXTRA_WORLD_ID = "worldId";

    private static final int TAB_EXPECT = 0;
    private static final int TAB_PARALLEL = 1;

    private View tabExpect;
    private View tabParallel;

    private int currentTab = TAB_EXPECT;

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
    private final String[][] scoreText = {
            {"6", "8"},
            {"8", "7"}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_world_result);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
        }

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

        long worldId = getIntent().getLongExtra(EXTRA_WORLD_ID, -1);
        if (worldId == -1) {
            bindSummary();
        } else {
            loadSummaryFromDb(worldId);
        }

        tabExpect = findViewById(R.id.tab_expect);
        tabParallel = findViewById(R.id.tab_parallel);
        tabExpect.setOnClickListener(v -> showTab(TAB_EXPECT));
        tabParallel.setOnClickListener(v -> showTab(TAB_PARALLEL));

        showTab(TAB_EXPECT);
    }

    private void loadSummaryFromDb(long worldId) {
        AppDatabase.IO.execute(() -> {
            WorldDao dao = AppDatabase.get(getApplicationContext()).worldDao();
            WorldEntity world = dao.getWorld(worldId);
            List<NodeEntity> nodes = world == null ? null : dao.getNodes(worldId);
            int retroCount = world == null ? 0 : dao.countRetrospects(worldId);

            NodeEntity chosenMain = null;
            if (nodes != null) {
                for (NodeEntity n : nodes) {
                    if (n.parentNodeId == null && n.selectedAt != null) { chosenMain = n; break; }
                }
            }
            RetrospectEntity chosenRetro = chosenMain == null ? null : dao.getRetrospect(chosenMain.id);

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (world == null) {
                    Toast.makeText(this, "세계를 찾을 수 없어요.", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                NodeEntity chosen = null, other = null;
                for (NodeEntity n : nodes) {
                    if (n.parentNodeId != null) continue;
                    if (n.selectedAt != null && chosen == null) chosen = n;
                    else other = n;
                }
                CharSequence mainNode = chosen != null
                        ? mainNodeText(chosen.title, other != null ? other.title : "")
                        : world.choice1 + " vs " + world.choice2;

                ((TextView) findViewById(R.id.tv_world_title)).setText(world.title);
                ((TextView) findViewById(R.id.tv_main_node)).setText(mainNode);
                ((TextView) findViewById(R.id.tv_months))
                        .setText(numberWithUnit(MyWorldActivity.monthsSince(world.createdAt), "개월"));
                ((TextView) findViewById(R.id.tv_node_count)).setText(numberWithUnit(nodes.size(), "개"));
                ((TextView) findViewById(R.id.tv_retro_count)).setText(numberWithUnit(retroCount, "개"));

                bindPath(buildPath(nodes));
                bindTopValues(buildTopValues(nodes));

                bindTabData(chosen, other, chosenRetro);
                showTab(currentTab);
            });
        });
    }

    private void bindTabData(NodeEntity chosen, NodeEntity other, RetrospectEntity retro) {
        String expectGain = chosen == null ? null : chosen.expect;
        String expectWorry = chosen == null ? null : chosen.worry;
        Integer expectScore = chosen == null ? null : chosen.satisfaction;

        String realGain = retro == null ? null : retro.gain;
        String realHardship = retro == null ? null : retro.hardship;
        Integer realScore = retro == null ? null : retro.satisfaction;

        String parallelGain = other == null ? null : other.expect;
        String parallelWorry = other == null ? null : other.worry;
        Integer parallelScore = other == null ? null : other.satisfaction;

        performance[TAB_EXPECT][0] = orEmpty(expectGain);
        performance[TAB_EXPECT][1] = orEmpty(realGain);
        problem[TAB_EXPECT][0] = orEmpty(expectWorry);
        problem[TAB_EXPECT][1] = orEmpty(realHardship);
        scoreText[TAB_EXPECT][0] = scoreOrDash(expectScore);
        scoreText[TAB_EXPECT][1] = scoreOrDash(realScore);

        performance[TAB_PARALLEL][0] = orEmpty(realGain);
        performance[TAB_PARALLEL][1] = orEmpty(parallelGain);
        problem[TAB_PARALLEL][0] = orEmpty(realHardship);
        problem[TAB_PARALLEL][1] = orEmpty(parallelWorry);
        scoreText[TAB_PARALLEL][0] = scoreOrDash(realScore);
        scoreText[TAB_PARALLEL][1] = scoreOrDash(parallelScore);
    }

    private static String orEmpty(String text) {
        return text == null || text.trim().isEmpty() ? "작성한 내용이 없어요" : text;
    }

    private static String scoreOrDash(Integer score) {
        return score == null ? "-" : String.valueOf(score);
    }

    private void bindSummary() {
        ((TextView) findViewById(R.id.tv_world_title)).setText("어쩌고저쩌고세계");
        ((TextView) findViewById(R.id.tv_main_node)).setText(mainNodeText("취업하기", "대학원 진학"));
        ((TextView) findViewById(R.id.tv_months)).setText(numberWithUnit(9, "개월"));
        ((TextView) findViewById(R.id.tv_node_count)).setText(numberWithUnit(62, "개"));
        ((TextView) findViewById(R.id.tv_retro_count)).setText(numberWithUnit(16, "개"));

        List<String> path = new ArrayList<>();
        path.add("대학원 진학");
        path.add("연구 집중");
        path.add("논문 작성");
        path.add("박사 진학");
        path.add("국내 박사");
        bindPath(path);

        List<String> values = new ArrayList<>();
        values.add("성장 가능성");
        values.add("안정성");
        values.add("자율성");
        bindTopValues(values);
    }

    private List<String> buildPath(List<NodeEntity> nodes) {
        List<NodeEntity> selected = new ArrayList<>();
        for (NodeEntity n : nodes) {
            if (n.selectedAt != null) selected.add(n);
        }
        Collections.sort(selected, (a, b) -> Long.compare(a.selectedAt, b.selectedAt));

        List<String> path = new ArrayList<>();
        for (NodeEntity n : selected) path.add(n.title);
        return path;
    }

    private List<String> buildTopValues(List<NodeEntity> nodes) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        boolean anySelected = false;
        for (NodeEntity n : nodes) {
            if (n.selectedAt != null) { anySelected = true; break; }
        }
        for (NodeEntity n : nodes) {
            if (anySelected && n.selectedAt == null) continue;
            if (n.values == null) continue;
            for (String v : n.values) {
                if (v == null || v.trim().isEmpty()) continue;
                String key = v.trim();
                Integer old = counts.get(key);
                counts.put(key, old == null ? 1 : old + 1);
            }
        }
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
        Collections.sort(entries, (a, b) -> Integer.compare(b.getValue(), a.getValue()));

        List<String> top = new ArrayList<>();
        for (int i = 0; i < entries.size() && i < 3; i++) top.add(entries.get(i).getKey());
        return top;
    }

    private void bindPath(List<String> path) {
        LinearLayout container = findViewById(R.id.layout_path_chips);
        container.removeAllViews();

        if (path.isEmpty()) {
            container.addView(emptyText("아직 선택한 길이 없어요"));
            return;
        }

        List<String> shown = new ArrayList<>();
        if (path.size() > 4) {
            shown.addAll(path.subList(0, 3));
            shown.add("...");
            shown.add(path.get(path.size() - 1));
        } else {
            shown.addAll(path);
        }

        for (int i = 0; i < shown.size(); i++) {
            if (i > 0) {
                TextView arrow = new TextView(this);
                arrow.setText(">");
                arrow.setTextSize(14);
                arrow.setTextColor(ContextCompat.getColor(this, R.color.result_chip_text));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMarginStart(dp(8));
                lp.setMarginEnd(dp(8));
                container.addView(arrow, lp);
            }
            TextView chip = new TextView(this, null, 0, R.style.ResultPathChip);
            chip.setText(shown.get(i));
            container.addView(chip);
        }
    }

    private void bindTopValues(List<String> values) {
        LinearLayout container = findViewById(R.id.layout_value_chips);
        container.removeAllViews();

        if (values.isEmpty()) {
            container.addView(emptyText("아직 정해진 가치가 없어요"));
            return;
        }

        for (int i = 0; i < values.size() && i < 3; i++) {
            TextView chip = new TextView(this, null, 0, R.style.ResultValueChip);
            chip.setText((i + 1) + " " + values.get(i));
            if (i == 0) {
                chip.setBackgroundResource(R.drawable.bg_result_value_chip_top);
                chip.setTextColor(ContextCompat.getColor(this, R.color.result_value_top_text));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.setMarginStart(dp(8));
            container.addView(chip, lp);
        }
    }

    private TextView emptyText(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTextColor(ContextCompat.getColor(this, R.color.result_gray));
        return tv;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showTab(int tab) {
        currentTab = tab;
        tabExpect.setSelected(tab == TAB_EXPECT);
        tabParallel.setSelected(tab == TAB_PARALLEL);

        bindRow(R.id.row_perf_1, labels[tab][0], performance[tab][0]);
        bindRow(R.id.row_perf_2, labels[tab][1], performance[tab][1]);
        bindRow(R.id.row_problem_1, labels[tab][0], problem[tab][0]);
        bindRow(R.id.row_problem_2, labels[tab][1], problem[tab][1]);
        bindScore(R.id.row_score,
                labels[tab][0], scoreText[tab][0],
                labels[tab][1], scoreText[tab][1]);
    }

    private void bindRow(int rowId, String label, String text) {
        View row = findViewById(rowId);
        ((TextView) row.findViewById(R.id.tv_label)).setText(label);
        ((TextView) row.findViewById(R.id.tv_text)).setText(text);
    }

    private void bindScore(int rowId, String label1, String value1, String label2, String value2) {
        View row = findViewById(rowId);
        ((TextView) row.findViewById(R.id.tv_label_1)).setText(label1);
        ((TextView) row.findViewById(R.id.tv_value_1)).setText(value1);
        ((TextView) row.findViewById(R.id.tv_label_2)).setText(label2);
        ((TextView) row.findViewById(R.id.tv_value_2)).setText(value2);
    }

    private CharSequence mainNodeText(String chosen, String other) {
        SpannableStringBuilder sb = new SpannableStringBuilder(chosen);
        sb.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.primary_blue)),
                0, chosen.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(" vs ").append(other);
        return sb;
    }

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
