package com.example.ifme;

import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.text.HtmlCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.NodeEntity;
import com.example.ifme.data.RetrospectEntity;
import com.example.ifme.data.WorldDao;
import com.example.ifme.data.WorldEntity;
import com.example.ifme.network.DecisionReportDto;
import com.example.ifme.network.RetrofitClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import retrofit2.Response;

public class ReportActivity extends AppCompatActivity {

    private static final String TAG = "ReportActivity";
    private static final Set<String> VALID_PERIOD_UNITS =
            new HashSet<>(Arrays.asList("일", "주", "개월", "년"));

    private static final int[] VALUE_BAR_COLORS = {
            0xFF7C6CF7, 0xFF5B3FE6, 0xFF5236C4, 0xFF42309A
    };

    private static class ReportData {
        String typeTitle, typeDesc;
        List<String> tags;
        String aiComment;
        float expectAvg, realAvg;
        String satisfactionDesc;
        Map<String, Integer> valueCounts;
        int worryTotal, worryHit;
        int reselectSame, reselectTotal;
    }

    private static class YearMonth implements Comparable<YearMonth> {
        final int year;
        final int month;

        YearMonth(int year, int month) {
            this.year = year;
            this.month = month;
        }

        String label() {
            return String.format(Locale.KOREA, "%d년 %d월", year, month);
        }

        @Override
        public int compareTo(YearMonth o) {
            if (this.year != o.year) return Integer.compare(o.year, this.year);
            return Integer.compare(o.month, this.month);
        }
    }

    private final Map<String, YearMonth> availableMonths = new LinkedHashMap<>();
    private final Map<String, ReportData> reportCache = new LinkedHashMap<>();
    private String currentMonth;
    private boolean isLoading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_report);
        FooterHelper.setup(this, FooterHelper.TAB_MYPAGE);

        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightNavigationBars(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
        }

        View footerContainer = findViewById(R.id.reportFooterContainer);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.reportRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, 0);
            footerContainer.setPadding(0, 0, 0, bars.bottom);
            return insets;
        });

        findViewById(R.id.reportBtnBack).setOnClickListener(v -> finish());
        findViewById(R.id.reportMonthBox).setOnClickListener(this::showMonthMenu);

        initAvailableMonthsFromDb();
    }

    private void initAvailableMonthsFromDb() {
        AppDatabase.IO.execute(() -> {
            WorldDao dao = AppDatabase.get(this).worldDao();
            List<WorldEntity> worlds = dao.getAllWorlds();
            TreeSet<YearMonth> ymSet = new TreeSet<>();
            Calendar cal = Calendar.getInstance();

            for (WorldEntity w : worlds) {
                for (NodeEntity n : dao.getNodes(w.id)) {
                    RetrospectEntity r = dao.getRetrospect(n.id);
                    if (r != null) {
                        long ts = r.updatedAt > 0 ? r.updatedAt : w.createdAt;
                        cal.setTimeInMillis(ts);
                        ymSet.add(new YearMonth(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1));
                    }
                }
            }

            runOnUiThread(() -> {
                availableMonths.clear();
                for (YearMonth ym : ymSet) {
                    availableMonths.put(ym.label(), ym);
                }

                if (availableMonths.isEmpty()) {
                    showEmptyState();
                } else {
                    String latestMonth = availableMonths.keySet().iterator().next();
                    selectMonth(latestMonth);
                }
            });
        });
    }

    private void showMonthMenu(View anchor) {
        if (isLoading || availableMonths.isEmpty()) return;

        PopupMenu popup = new PopupMenu(this, anchor);
        Menu menu = popup.getMenu();
        for (String month : availableMonths.keySet()) {
            MenuItem item = menu.add(0, Menu.NONE, Menu.NONE, month);
            item.setChecked(month.equals(currentMonth));
        }
        menu.setGroupCheckable(0, true, true);

        popup.setOnMenuItemClickListener(item -> {
            selectMonth(item.getTitle().toString());
            return true;
        });
        popup.show();
    }

    private void selectMonth(String monthLabel) {
        currentMonth = monthLabel;
        ((TextView) findViewById(R.id.reportMonthSelect)).setText(monthLabel);

        ReportData cached = reportCache.get(monthLabel);
        if (cached != null) {
            showReport(monthLabel, cached);
            return;
        }

        YearMonth targetYm = availableMonths.get(monthLabel);
        if (targetYm != null) {
            fetchDecisionReportFromApi(monthLabel, targetYm);
        }
    }

    private void fetchDecisionReportFromApi(String monthLabel, YearMonth targetYm) {
        isLoading = true;
        ((TextView) findViewById(R.id.reportTypeTitle)).setText("리포트 분석 중...");
        ((TextView) findViewById(R.id.reportTypeDesc)).setText("AI가 이번 달의 선택과 회고를 정리하고 있어요.");

        AppDatabase.IO.execute(() -> {
            try {
                DecisionReportDto.DecisionReportRequest request = buildRequestForMonth(targetYm);
                if (request.worlds.isEmpty()) {
                    runOnUiThread(() -> {
                        isLoading = false;
                        showEmptyState();
                    });
                    return;
                }

                Response<DecisionReportDto.DecisionReportResponse> response =
                        RetrofitClient.getApi().createDecisionReport(request).execute();

                if (response.isSuccessful() && response.body() != null) {
                    ReportData mapped = mapResponseToReportData(response.body());
                    runOnUiThread(() -> {
                        isLoading = false;
                        reportCache.put(monthLabel, mapped);
                        showReport(monthLabel, mapped);
                    });
                } else {
                    String errBody = response.errorBody() != null ? response.errorBody().string() : "";
                    Log.e(TAG, "API error " + response.code() + ": " + errBody);
                    runOnUiThread(() -> {
                        isLoading = false;
                        ((TextView) findViewById(R.id.reportTypeTitle)).setText("불러오기 실패");
                        ((TextView) findViewById(R.id.reportTypeDesc))
                                .setText("서버 응답 오류 (" + response.code() + ")");
                        Toast.makeText(this, "리포트 생성에 실패했습니다.", Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Network failure", e);
                runOnUiThread(() -> {
                    isLoading = false;
                    ((TextView) findViewById(R.id.reportTypeTitle)).setText("연결 오류");
                    ((TextView) findViewById(R.id.reportTypeDesc))
                            .setText("AI 서버와 연결할 수 없습니다. 네트워크를 확인해주세요.");
                    Toast.makeText(this, "서버 연결 실패: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private DecisionReportDto.DecisionReportRequest buildRequestForMonth(YearMonth targetYm) {
        WorldDao dao = AppDatabase.get(this).worldDao();
        List<WorldEntity> allWorlds = dao.getAllWorlds();
        List<DecisionReportDto.ReportWorldInput> reportWorlds = new ArrayList<>();
        Calendar cal = Calendar.getInstance();

        for (WorldEntity w : allWorlds) {
            List<NodeEntity> dbNodes = dao.getNodes(w.id);
            if (dbNodes.isEmpty()) continue;

            Map<Long, NodeEntity> nodeMap = new HashMap<>();
            for (NodeEntity n : dbNodes) {
                nodeMap.put(n.id, n);
            }

            boolean hasTargetMonthRetrospect = false;
            List<DecisionReportDto.NodeInput> nodeInputs = new ArrayList<>();

            for (NodeEntity n : dbNodes) {
                RetrospectEntity r = dao.getRetrospect(n.id);
                DecisionReportDto.RetrospectInput retroInput = null;

                if (r != null) {
                    long ts = r.updatedAt > 0 ? r.updatedAt : w.createdAt;
                    cal.setTimeInMillis(ts);
                    int rYear = cal.get(Calendar.YEAR);
                    int rMonth = cal.get(Calendar.MONTH) + 1;
                    if (rYear == targetYm.year && rMonth == targetYm.month) {
                        hasTargetMonthRetrospect = true;
                    }

                    List<String> retroValues = r.values != null ? new ArrayList<>(r.values) : new ArrayList<>();
                    if (r.customValue != null && !r.customValue.trim().isEmpty()
                            && !retroValues.contains(r.customValue.trim())) {
                        retroValues.add(r.customValue.trim());
                    }

                    retroInput = new DecisionReportDto.RetrospectInput();
                    retroInput.values = retroValues;
                    retroInput.gain = r.gain;
                    retroInput.hardship = r.hardship;
                    retroInput.satisfaction = clampSatisfaction(r.satisfaction);
                    retroInput.updatedAt = ts;
                }

                DecisionReportDto.NodeInput ni = new DecisionReportDto.NodeInput();
                ni.nodeId = n.id;
                ni.parentNodeId = n.parentNodeId;
                ni.depth = calcNodeDepth(n, nodeMap);
                ni.title = n.title;
                ni.values = n.values != null ? n.values : Collections.emptyList();
                ni.expect = n.expect;
                ni.worry = n.worry;
                ni.satisfaction = clampSatisfaction(n.satisfaction);
                ni.selected = (n.selectedAt != null);
                ni.selectedAt = n.selectedAt;
                ni.retrospect = retroInput;
                nodeInputs.add(ni);
            }

            if (hasTargetMonthRetrospect) {
                DecisionReportDto.WorldInput wi = new DecisionReportDto.WorldInput();
                wi.worldId = w.id;
                wi.title = w.title;
                wi.choice1 = w.choice1;
                wi.choice2 = w.choice2;
                wi.periodValue = Math.max(1, w.periodValue);
                wi.periodUnit = VALID_PERIOD_UNITS.contains(w.periodUnit) ? w.periodUnit : "개월";
                wi.createdAt = w.createdAt;
                wi.finished = w.finished;

                reportWorlds.add(new DecisionReportDto.ReportWorldInput(wi, nodeInputs, null, null));
            }
        }

        return new DecisionReportDto.DecisionReportRequest(targetYm.year, targetYm.month, reportWorlds);
    }

    private int calcNodeDepth(NodeEntity node, Map<Long, NodeEntity> nodeMap) {
        int depth = 1;
        Set<Long> visited = new HashSet<>();
        Long parentId = node.parentNodeId;
        while (parentId != null && visited.add(parentId)) {
            depth++;
            NodeEntity parent = nodeMap.get(parentId);
            parentId = (parent != null) ? parent.parentNodeId : null;
        }
        return depth;
    }

    private int clampSatisfaction(int val) {
        return Math.max(0, Math.min(10, val));
    }

    private ReportData mapResponseToReportData(DecisionReportDto.DecisionReportResponse res) {
        ReportData data = new ReportData();
        data.typeTitle = res.type.title;
        data.typeDesc = res.type.description;
        data.tags = res.type.keywords != null ? res.type.keywords : Collections.emptyList();

        data.expectAvg = res.satisfaction.expectedAvg;
        data.realAvg = res.satisfaction.actualAvg;

        float gap = res.satisfaction.gap;
        String summaryLine;
        if (Math.abs(gap) < 0.05f) {
            summaryLine = "평균적으로 기대와 실제 만족도가 비슷했어요.";
        } else if (gap > 0) {
            summaryLine = String.format(Locale.KOREA, "평균적으로 기대가 실제보다 %.1f점 높았어요.", gap);
        } else {
            summaryLine = String.format(Locale.KOREA, "평균적으로 실제가 기대보다 %.1f점 높았어요.", -gap);
        }
        data.satisfactionDesc = summaryLine + "<br>" + res.satisfaction.comment;

        data.valueCounts = new LinkedHashMap<>();
        if (res.topValues != null) {
            for (DecisionReportDto.TopValueItem item : res.topValues) {
                data.valueCounts.put(item.name, item.count);
            }
        }

        data.worryTotal = res.worryHit.total;
        data.worryHit = res.worryHit.happened;

        data.reselectSame = res.chooseAgain.same;
        data.reselectTotal = res.chooseAgain.total;

        data.aiComment = res.oneLiner;
        return data;
    }

    private void showEmptyState() {
        Calendar cal = Calendar.getInstance();
        String defaultMonth = String.format(Locale.KOREA, "%d년 %d월",
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
        ((TextView) findViewById(R.id.reportMonthSelect)).setText(defaultMonth);
        ((TextView) findViewById(R.id.reportTypeTitle)).setText("회고 기록이 없어요");
        ((TextView) findViewById(R.id.reportTypeDesc))
                .setText("선택 노드의 회고를 작성하면 월간 의사결정 리포트가 생성됩니다.");
        ((TextView) findViewById(R.id.reportAiComment))
                .setText("첫 회고를 남기고 나만의 의사결정 패턴을 확인해 보세요!");
    }

    private void showReport(String month, ReportData data) {
        if (data == null) return;
        currentMonth = month;

        ((TextView) findViewById(R.id.reportMonthSelect)).setText(month);
        ((TextView) findViewById(R.id.reportTypeTitle)).setText(data.typeTitle);
        ((TextView) findViewById(R.id.reportTypeDesc)).setText(data.typeDesc);
        fillTags(findViewById(R.id.reportTagList), data.tags);

        TableLayout satisfactionTable = findViewById(R.id.reportSatisfactionTable);
        satisfactionTable.removeAllViews();
        addBarRow(satisfactionTable, "예상", String.valueOf(data.expectAvg),
                Math.round(data.expectAvg * 10), 0xFFC9BFF5, 0xFF8C8FE0, 0xFFFFFFFF);
        addBarRow(satisfactionTable, "실제", String.valueOf(data.realAvg),
                Math.round(data.realAvg * 10), 0xFF9CB5F5, 0xFF8C8FE0, 0xFFFFFFFF);
        ((TextView) findViewById(R.id.reportSatisfactionDesc)).setText(
                HtmlCompat.fromHtml(data.satisfactionDesc, HtmlCompat.FROM_HTML_MODE_LEGACY));

        TableLayout valueTable = findViewById(R.id.reportValueTable);
        valueTable.removeAllViews();
        int maxCount = 1;
        for (int c : data.valueCounts.values()) maxCount = Math.max(maxCount, c);
        int rank = 0;
        for (Map.Entry<String, Integer> e : data.valueCounts.entrySet()) {
            if (rank >= VALUE_BAR_COLORS.length) break;
            addBarRow(valueTable, e.getKey(), e.getValue() + "회",
                    e.getValue() * 100 / maxCount, VALUE_BAR_COLORS[rank],
                    0xFFFFFFFF, 0xFF9A9DE6);
            rank++;
        }

        fillWorryDots(findViewById(R.id.reportWorryDots), data.worryTotal, data.worryHit);
        ((TextView) findViewById(R.id.reportWorryDesc)).setText(HtmlCompat.fromHtml(
                "걱정 " + data.worryTotal + "개 중<br><b>" + data.worryHit + "개</b>만 실제로 일어났어요",
                HtmlCompat.FROM_HTML_MODE_LEGACY));

        ((TextView) findViewById(R.id.reportReselectSame)).setText(String.valueOf(data.reselectSame));
        ((TextView) findViewById(R.id.reportReselectTotal)).setText("/ " + data.reselectTotal);
        ((TextView) findViewById(R.id.reportReselectDesc)).setText(HtmlCompat.fromHtml(
                "회고에서 <b>같은 선택</b>을<br>하겠다고 답했어요",
                HtmlCompat.FROM_HTML_MODE_LEGACY));

        ((TextView) findViewById(R.id.reportAiComment)).setText(data.aiComment);
    }

    private void fillTags(LinearLayout container, List<String> tags) {
        container.removeAllViews();

        int count = Math.min(tags.size(), 3);
        for (int i = 0; i < count; i++) {
            TextView tag = new TextView(this);
            tag.setText("#" + tags.get(i));
            tag.setTextColor(0xFFFFFFFF);
            tag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tag.setTypeface(ResourcesCompat.getFont(this, R.font.suite_medium));
            tag.setGravity(Gravity.CENTER);
            tag.setBackgroundResource(R.drawable.bg_report_tag);
            tag.setPadding(dp(12), dp(5), dp(12), dp(5));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) params.setMarginStart(dp(8));
            container.addView(tag, params);
        }
    }

    private void addBarRow(TableLayout table, String label, String valueText, int progress,
                           int barColor, int labelColor, int valueColor) {
        TableRow row = new TableRow(this);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextColor(labelColor);
        labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        labelView.setTypeface(ResourcesCompat.getFont(this, R.font.suite_medium));
        labelView.setPadding(0, 0, dp(14), 0);

        int p = Math.max(0, Math.min(100, progress));

        LinearLayout track = new LinearLayout(this);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(roundRect(0xFF33343F));

        View fill = new View(this);
        fill.setBackground(roundRect(barColor));
        track.addView(fill, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, p));

        View rest = new View(this);
        track.addView(rest, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 100 - p));

        TextView valueView = new TextView(this);
        valueView.setText(valueText);
        valueView.setTextColor(valueColor);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        valueView.setTypeface(ResourcesCompat.getFont(this, R.font.suite_medium));
        valueView.setPadding(dp(12), 0, 0, 0);

        row.addView(labelView);
        row.addView(track, new TableRow.LayoutParams(TableRow.LayoutParams.MATCH_PARENT, dp(10)));
        row.addView(valueView);

        TableLayout.LayoutParams rowParams = new TableLayout.LayoutParams(
                TableLayout.LayoutParams.MATCH_PARENT, TableLayout.LayoutParams.WRAP_CONTENT);
        if (table.getChildCount() > 0) rowParams.topMargin = dp(10);
        table.addView(row, rowParams);
    }

    private GradientDrawable roundRect(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(5));
        return shape;
    }

    private void fillWorryDots(GridLayout grid, int total, int hit) {
        grid.removeAllViews();
        for (int i = 0; i < total; i++) {
            View dot = new View(this);
            dot.setBackgroundResource(i < hit
                    ? R.drawable.bg_report_dot_filled
                    : R.drawable.bg_report_dot_empty);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = dp(24);
            params.height = dp(24);
            params.setMargins(0, 0, dp(6), dp(6));
            grid.addView(dot, params);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}