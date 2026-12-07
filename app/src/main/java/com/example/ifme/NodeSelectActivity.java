package com.example.ifme;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.MarginPageTransformer;
import androidx.viewpager2.widget.ViewPager2;

import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.NodeEntity;
import com.example.ifme.data.RetrospectEntity;
import com.example.ifme.data.WorldDao;
import com.example.ifme.data.WorldEntity;

import java.util.ArrayList;

public class NodeSelectActivity extends AppCompatActivity {

    public static final String EXTRA_WORLD_TITLE = "worldTitle";
    public static final String EXTRA_NODE_IDS = "nodeIds";
    public static final String EXTRA_START_NODE_ID = "startNodeId";
    public static final String EXTRA_BRANCH_NUMBER = "branchNumber";

    public static final String RESULT_SELECTED_NODE_ID = "selectedNodeId";

    static final int REQUEST_RETROSPECT = 1;
    static final int REQUEST_COMPARE = 2;

    ViewPager2 vpNodeCards;
    LinearLayout layoutIndicator;
    Button btnPrimary, btnCompare;

    ArrayList<NodeCard> cards;
    NodeCardAdapter adapter;

    int selectedIndex = -1;
    boolean reviewWritten = false;
    boolean mainBranch = false;
    boolean worldFinished = false;

    boolean[] savedChips;
    String savedCustom, savedGain, savedHardship, savedLoss;
    int savedSatisfaction = 7;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_node_select);

        ImageButton btnBack = findViewById(R.id.btn_back);
        TextView tvWorldTitle = findViewById(R.id.tv_world_title);
        vpNodeCards = findViewById(R.id.vp_node_cards);
        layoutIndicator = findViewById(R.id.layout_indicator);
        btnPrimary = findViewById(R.id.btn_primary);
        btnCompare = findViewById(R.id.btn_compare);

        String worldTitle = getIntent().getStringExtra(EXTRA_WORLD_TITLE);
        tvWorldTitle.setText(worldTitle == null ? "(세계 제목)" : worldTitle);

        long[] nodeIds = getIntent().getLongArrayExtra(EXTRA_NODE_IDS);
        if (nodeIds != null && nodeIds.length > 0) {
            loadCardsFromDb(nodeIds);
        } else {
            cards = new ArrayList<NodeCard>();
            cards.add(new NodeCard(1, "취업하기",
                    new String[] { "안정", "성장", "인정" },
                    "졸업 후 돈을 바로 벌 수 있다. 회사에서 실무 경험을 쌓으면서 커리어를 빨리 시작할 수 있을 것 같다.",
                    "원하는 직무가 아닐 수도 있다.",
                    "공부를 더 할 수 있는 시간",
                    7));
            cards.add(new NodeCard(2, "대학원 진학하기",
                    new String[] { "성장", "전문성", "인정" },
                    "전문성을 쌓을 수 있다.",
                    "졸업이 늦어지고 그동안 수입이 없다.",
                    "바로 돈을 벌 수 있는 기회",
                    6));
            showCards(0);
        }

        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnPrimary.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (cards == null || cards.isEmpty() || worldFinished) return;
                int current = vpNodeCards.getCurrentItem();

                if (selectedIndex == -1) {
                    long nodeId = cards.get(current).nodeId;
                    if (nodeId == -1) {
                        markSelected(current);
                    } else {
                        saveSelection(current, nodeId);
                    }
                } else if (current == selectedIndex) {
                    openRetrospect();
                }
            }
        });

        btnCompare.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openCompare();
            }
        });
    }
    void saveSelection(int position, long nodeId) {
        btnPrimary.setEnabled(false);
        AppDatabase.IO.execute(() -> {
            boolean ok;
            try {
                ok = AppDatabase.get(getApplicationContext()).worldDao()
                        .selectNode(nodeId, System.currentTimeMillis());
            } catch (Exception e) {
                ok = false;
            }
            boolean saved = ok;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (!saved) {
                    Toast.makeText(this, "선택을 저장하지 못했어요. 다시 시도해주세요.", Toast.LENGTH_SHORT).show();
                    updateButtons(vpNodeCards.getCurrentItem());
                    return;
                }
                markSelected(position);
                Intent result = new Intent();
                result.putExtra(RESULT_SELECTED_NODE_ID, nodeId);
                setResult(RESULT_OK, result);
            });
        });
    }
    void markSelected(int position) {
        selectedIndex = position;
        adapter.setSelectedIndex(position);
        updateButtons(vpNodeCards.getCurrentItem());
    }

    void loadCardsFromDb(long[] nodeIds) {
        long startNodeId = getIntent().getLongExtra(EXTRA_START_NODE_ID, -1);
        int branchNumber = getIntent().getIntExtra(EXTRA_BRANCH_NUMBER, 1);

        AppDatabase.IO.execute(() -> {
            WorldDao dao = AppDatabase.get(getApplicationContext()).worldDao();
            ArrayList<NodeCard> loaded = new ArrayList<>();
            RetrospectEntity retrospect = null;
            boolean main = false;
            boolean finished = false;
            for (long id : nodeIds) {
                NodeEntity e = dao.getNode(id);
                if (e == null) continue;
                if (e.parentNodeId == null) main = true;
                if (loaded.isEmpty()) {
                    WorldEntity world = dao.getWorld(e.worldId);
                    finished = world != null && world.finished;
                }
                NodeCard card = new NodeCard(branchNumber, e.title,
                        e.values.toArray(new String[0]),
                        e.expect, e.worry, e.giveUp, e.satisfaction);
                card.nodeId = e.id;
                card.selected = e.selectedAt != null;
                if (card.selected && retrospect == null) retrospect = dao.getRetrospect(e.id);
                loaded.add(card);
            }

            RetrospectEntity savedRetrospect = retrospect != null && !retrospect.isDraft ? retrospect : null;
            boolean isMain = main;
            boolean isFinished = finished;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                mainBranch = isMain;
                worldFinished = isFinished;
                if (savedRetrospect != null) applyRetrospect(savedRetrospect);
                if (loaded.isEmpty()) {
                    Toast.makeText(this, "노드를 찾을 수 없습니다.", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                cards = loaded;
                int start = 0;
                for (int i = 0; i < cards.size(); i++) {
                    if (cards.get(i).nodeId == startNodeId) start = i;
                    if (cards.get(i).selected) selectedIndex = i;
                }
                showCards(start);
            });
        });
    }

    void applyRetrospect(RetrospectEntity r) {
        reviewWritten = true;
        savedChips = RetrospectActivity.chipsFromValues(r);
        savedCustom = r.customValue;
        savedGain = r.gain;
        savedHardship = r.hardship;
        savedLoss = r.loss;
        savedSatisfaction = r.satisfaction;
    }

    void showCards(int startPosition) {
        setupViewPager();
        setupIndicator();
        if (selectedIndex != -1) adapter.setSelectedIndex(selectedIndex);
        vpNodeCards.setCurrentItem(startPosition, false);
        updateIndicator(startPosition);
        updateButtons(startPosition);
    }

    void setupViewPager() {
        adapter = new NodeCardAdapter(cards);
        vpNodeCards.setAdapter(adapter);
        vpNodeCards.setOffscreenPageLimit(1);
        vpNodeCards.setPageTransformer(new MarginPageTransformer(dpToPx(16)));

        RecyclerView innerList = (RecyclerView) vpNodeCards.getChildAt(0);
        innerList.setPadding(dpToPx(48), 0, dpToPx(48), 0);
        innerList.setClipToPadding(false);
        innerList.setOverScrollMode(View.OVER_SCROLL_NEVER);

        vpNodeCards.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateIndicator(position);
                updateButtons(position);
            }
        });
    }

    void openRetrospect() {
        NodeCard selected = cards.get(selectedIndex);

        Intent intent = new Intent(getApplicationContext(), RetrospectActivity.class);
        intent.putExtra("vsTitle", cards.size() >= 2
                ? cards.get(0).title + " VS " + cards.get(1).title
                : selected.title);
        intent.putExtra("nodeTitle", selected.title);
        intent.putExtra(RetrospectActivity.EXTRA_NODE_ID, selected.nodeId);
        intent.putExtra("pastExpect", selected.expect);
        intent.putExtra("pastWorry", selected.worry);
        intent.putExtra("pastGiveUp", selected.giveUp);

        if (reviewWritten) {
            intent.putExtra("chipSelected", savedChips);
            intent.putExtra("customValue", savedCustom);
            intent.putExtra("gainText", savedGain);
            intent.putExtra("hardshipText", savedHardship);
            intent.putExtra("lossText", savedLoss);
            intent.putExtra("satisfaction", savedSatisfaction);
        }

        startActivityForResult(intent, REQUEST_RETROSPECT);
    }
    void openCompare() {
        if (selectedIndex == -1 || !reviewWritten) return;
        Intent intent = new Intent(getApplicationContext(), CompareActivity.class);
        long chosenId = cards.get(selectedIndex).nodeId;
        if (chosenId != -1) {
            long otherId = -1;
            for (int i = 0; i < cards.size(); i++) {
                if (i != selectedIndex) otherId = cards.get(i).nodeId;
            }
            intent.putExtra(CompareActivity.EXTRA_CHOSEN_NODE_ID, chosenId);
            intent.putExtra(CompareActivity.EXTRA_OTHER_NODE_ID, otherId);
        }
        startActivityForResult(intent, REQUEST_COMPARE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_COMPARE && resultCode == CompareActivity.RESULT_BACK_TO_TREE) {
            finish();
            return;
        }
        if (requestCode == REQUEST_RETROSPECT && resultCode == RetrospectActivity.RESULT_WORLD_FINISHED) {
            setResult(RetrospectActivity.RESULT_WORLD_FINISHED, data);
            finish();
            return;
        }
        if (requestCode == REQUEST_RETROSPECT && resultCode == RESULT_OK && data != null) {
            reviewWritten = true;

            savedChips = data.getBooleanArrayExtra("chipSelected");
            savedCustom = data.getStringExtra("customValue");
            savedGain = data.getStringExtra("gainText");
            savedHardship = data.getStringExtra("hardshipText");
            savedLoss = data.getStringExtra("lossText");
            savedSatisfaction = data.getIntExtra("satisfaction", 7);

            updateButtons(vpNodeCards.getCurrentItem());
        }
    }

    void updateButtons(int position) {
        if (worldFinished) {
            boolean reviewedCard = reviewWritten && position == selectedIndex;
            setButton(btnPrimary, reviewedCard ? "회고 완료" : "종료된 세계", false);
            setButton(btnCompare, "비교하기", reviewWritten);
            return;
        }
        if (selectedIndex == -1) {
            setButton(btnPrimary, "선택", true);
            setButton(btnCompare, "비교하기", false);
        } else if (position == selectedIndex) {
            if (reviewWritten && mainBranch) {
                setButton(btnPrimary, "회고 완료", false);
            } else if (reviewWritten) {
                setButton(btnPrimary, "회고 수정하기", true);
            } else {
                setButton(btnPrimary, "회고 작성하기", true);
            }
            setButton(btnCompare, "비교하기", reviewWritten);
        } else {
            setButton(btnPrimary, "회고 작성하기", false);
            setButton(btnCompare, "비교하기", reviewWritten);
        }
    }

    void setButton(Button button, String text, boolean active) {
        button.setText(text);
        button.setEnabled(active);
        if (active) {
            button.setBackgroundResource(R.drawable.bg_node_btn_select);
            button.setTextColor(0xFF111111);
        } else {
            button.setBackgroundResource(R.drawable.bg_node_btn_compare);
            button.setTextColor(0xFF8A8A8A);
        }
    }

    void setupIndicator() {
        layoutIndicator.removeAllViews();
        for (int i = 0; i < cards.size(); i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dpToPx(6), dpToPx(6));
            params.setMargins(dpToPx(3), 0, dpToPx(3), 0);
            dot.setLayoutParams(params);
            dot.setBackgroundResource(R.drawable.bg_node_indicator);
            layoutIndicator.addView(dot);
        }
        updateIndicator(0);
    }

    void updateIndicator(int selectedPosition) {
        for (int i = 0; i < layoutIndicator.getChildCount(); i++) {
            View dot = layoutIndicator.getChildAt(i);
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) dot.getLayoutParams();
            if (i == selectedPosition) {
                params.width = dpToPx(40);
            } else {
                params.width = dpToPx(6);
            }
            dot.setLayoutParams(params);
        }
    }

    int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}