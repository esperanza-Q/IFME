package com.example.ifme;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ifme.data.WorldSummaryEntity;

import java.util.Arrays;
import java.util.List;

public class SummaryCardAdapter extends RecyclerView.Adapter<SummaryCardAdapter.CardViewHolder> {

    private static final int TYPE_EXPECT = 0;
    private static final int TYPE_PARALLEL = 1;

    public static final float DESIGN_WIDTH_DP = 411f;

    public static float designScale(Context context) {
        return context.getResources().getConfiguration().screenWidthDp / DESIGN_WIDTH_DP;
    }

    public static int scaledPx(Context context, float designDp) {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round(designDp * designScale(context) * density);
    }

    private final WorldSummaryEntity summary;

    public SummaryCardAdapter() {
        this(null);
    }

    public SummaryCardAdapter(WorldSummaryEntity summary) {
        this.summary = summary;
    }

    static class CardViewHolder extends RecyclerView.ViewHolder {
        CardViewHolder(@NonNull View itemView) {
            super(itemView);
        }
    }

    @Override
    public int getItemCount() {
        return 2;
    }

    @Override
    public int getItemViewType(int position) {
        return position == 0 ? TYPE_EXPECT : TYPE_PARALLEL;
    }

    @NonNull
    @Override
    public CardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == TYPE_EXPECT
                ? R.layout.item_summary_card_expect
                : R.layout.item_summary_card_parallel;
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new CardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CardViewHolder holder, int position) {
        if (getItemViewType(position) == TYPE_EXPECT) {
            bindExpect(holder.itemView);
        } else {
            bindParallel(holder.itemView);
        }
    }

    private void bindExpect(View v) {
        Context context = v.getContext();
        ViewGroup.LayoutParams titleLp = v.findViewById(R.id.row_title).getLayoutParams();
        titleLp.width = scaledPx(context, 219);
        v.findViewById(R.id.row_title).setLayoutParams(titleLp);
        v.findViewById(R.id.row_title).setMinimumHeight(scaledPx(context, 28));

        setText(v, R.id.tv_subtitle, "예상 vs 현실");
        if (summary != null) {
            setText(v, R.id.tv_title, summary.chosenTitle);
            bindScore(v.findViewById(R.id.row_score_1), "예상", summary.expectScore);
            bindScore(v.findViewById(R.id.row_score_2), "실제", summary.realScore);
            setText(v, R.id.tv_expect_body, summary.expectBody);
            setText(v, R.id.tv_worry_body, summary.worryBody);
            setText(v, R.id.tv_ai_body, summary.oneLine);
            return;
        }

        setText(v, R.id.tv_title, "취업하기");
        bindScore(v.findViewById(R.id.row_score_1), "예상", 8);
        bindScore(v.findViewById(R.id.row_score_2), "실제", 7);
        setText(v, R.id.tv_expect_body,
                "빠른 경제적 독립과 실무 경험을 기대했고, 실제로 첫 월급으로 자취방을 마련하고 프로덕션 서비스를 배포하며 성장했습니다. 여기는 한 3줄로 정해넣고");
        setText(v, R.id.tv_worry_body,
                "번아웃을 걱정했으나, 2개월 간 레거시 코드 파악에 어려움을 겪었지만 팀 코드 리뷰 문화 덕분에 무난히 적응했습니다. 초반 적응의 벽은 있었지만, 경제");
        setText(v, R.id.tv_ai_body,
                "초반 적응의 벽은 있었지만, 경제적 독립과 실전 역량이라는 핵심 목표를 모두 이뤄낸 선택이었습니다.");
    }

    private void bindParallel(View v) {
        if (summary != null) {
            setText(v, R.id.tv_title, summary.chosenTitle + " vs\n" + summary.otherTitle);
            bindPath(v.findViewById(R.id.panel_chosen),
                    "선택한 길 | " + summary.chosenTitle, summary.realScore,
                    summary.chosenBullets, summary.chosenTags);
            bindPath(v.findViewById(R.id.panel_other),
                    "선택하지 않은 길 | " + summary.otherTitle, summary.otherScore,
                    summary.otherBullets, summary.otherTags);
            return;
        }

        setText(v, R.id.tv_title, "취업하기 vs\n대학원 진학하기");
        bindPath(v.findViewById(R.id.panel_chosen),
                "선택한 길 | 취업하기", 7,
                "• 실무 6개월 차 주니어 개발자\n• 매달 쌓이는 월급과 빠른 서비스 배포 속에서 실전 협업 감각을 익히는 중",
                Arrays.asList("#실무경험", "#경제적독립", "#빠른성장"));
        bindPath(v.findViewById(R.id.panel_other),
                "선택하지 않은 길 | 대학원 가기", 4,
                "• AI 연구실 석사 1학기생\n• 탐색 논문을 읽고 실험 데이터를 분석하며 특정 분야의 깊은 학술적 전문성을 쌓음",
                Arrays.asList("#연구깊이", "#학위과정", "#전문성"));
    }

    private void bindPath(View panel, String pill, int score, String bullets, List<String> tags) {
        setText(panel, R.id.tv_pill, pill);
        bindScore(panel.findViewById(R.id.row_score), "만족도", score);
        setText(panel, R.id.tv_bullets, bullets);
        int[] tagIds = {R.id.tv_tag_1, R.id.tv_tag_2, R.id.tv_tag_3};
        for (int i = 0; i < tagIds.length; i++) {
            TextView tag = panel.findViewById(tagIds[i]);
            boolean has = tags != null && i < tags.size();
            tag.setVisibility(has ? View.VISIBLE : View.GONE);
            if (has) tag.setText(tags.get(i));
        }
    }

    private void bindScore(View row, String label, int score) {
        setText(row, R.id.tv_label, label);
        setText(row, R.id.tv_value, score + "점");
        ((ProgressBar) row.findViewById(R.id.pb_score)).setProgress(score * 10);
    }

    private void setText(View parent, int id, String text) {
        ((TextView) parent.findViewById(id)).setText(text);
    }
}
