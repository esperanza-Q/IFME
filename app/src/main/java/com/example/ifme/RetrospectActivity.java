package com.example.ifme;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ifme.ai.CompareSummaryRepository;
import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.RetrospectEntity;
import com.example.ifme.data.WorldDao;

import java.util.ArrayList;
import java.util.List;

import com.example.ifme.data.NodeEntity;

public class RetrospectActivity extends AppCompatActivity {

    public static final String EXTRA_NODE_ID = "nodeId";

    public static final int RESULT_WORLD_FINISHED = RESULT_FIRST_USER + 10;
    public static final String EXTRA_FINISHED_WORLD_ID = "finishedWorldId";

    static final String[] VALUE_LABELS = { "안정", "성장", "전문성", "도전", "인정",
            "자유", "관계", "여유", "의미", "기타" };

    long nodeId = -1;
    boolean saving = false;
    Button btnDone, btnDraft;

    Integer[] chipIds = { R.id.chip1, R.id.chip2, R.id.chip3, R.id.chip4, R.id.chip5,
            R.id.chip6, R.id.chip7, R.id.chip8, R.id.chip9, R.id.chip10 };
    TextView[] chips = new TextView[10];
    boolean[] chipSelected = new boolean[10];
    int selectedCount = 0;
    static final int ETC_INDEX = 9;

    LinearLayout layoutCustomValue;
    EditText etCustomValue;
    String customValue = "";

    EditText etGain, etHardship;
    SeekBar sbSatisfaction;
    TextView tvLevel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_retrospect);

        ImageButton btnBack = findViewById(R.id.btn_back);
        TextView tvVsTitle = findViewById(R.id.tv_vs_title);
        TextView tvNodeTitle = findViewById(R.id.tv_node_title);
        layoutCustomValue = findViewById(R.id.layout_custom_value);
        etCustomValue = findViewById(R.id.et_custom_value);
        Button btnAddValue = findViewById(R.id.btn_add_value);
        etGain = findViewById(R.id.et_gain);
        etHardship = findViewById(R.id.et_hardship);
        sbSatisfaction = findViewById(R.id.sb_satisfaction);
        tvLevel = findViewById(R.id.tv_level);
        btnDone = findViewById(R.id.btn_done);
        btnDraft = findViewById(R.id.btn_draft);

        for (int i = 0; i < chipIds.length; i++) {
            final int index = i;
            chips[i] = findViewById(chipIds[i]);
            chips[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    toggleChip(index);
                }
            });
        }

        btnAddValue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String text = etCustomValue.getText().toString().trim();
                if (text.length() == 0) {
                    Toast.makeText(getApplicationContext(), "가치를 입력해주세요", Toast.LENGTH_SHORT).show();
                    return;
                }
                customValue = text;
                chips[ETC_INDEX].setText(text);
                layoutCustomValue.setVisibility(View.GONE);
            }
        });

        Intent intent = getIntent();
        nodeId = intent.getLongExtra(EXTRA_NODE_ID, -1);
        loadNodeInfo();
        String vsTitle = intent.getStringExtra("vsTitle");
        String nodeTitle = intent.getStringExtra("nodeTitle");
        String pastExpect = intent.getStringExtra("pastExpect");
        String pastWorry = intent.getStringExtra("pastWorry");

        if (vsTitle != null) tvVsTitle.setText(vsTitle);
        if (nodeTitle != null) tvNodeTitle.setText(nodeTitle);

        setupPastAnswer((TextView) findViewById(R.id.tv_past_gain), (TextView) findViewById(R.id.tv_more_gain), pastExpect);
        setupPastAnswer((TextView) findViewById(R.id.tv_past_hardship), (TextView) findViewById(R.id.tv_more_hardship), pastWorry);

        applySaved(intent.getBooleanArrayExtra("chipSelected"),
                intent.getStringExtra("customValue"),
                intent.getStringExtra("gainText"),
                intent.getStringExtra("hardshipText"),
                intent.getIntExtra("satisfaction", 7));

        sbSatisfaction.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvLevel.setText("Lv." + progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnDraft.setOnClickListener(v -> saveDraft());

        btnDone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (chipSelected[ETC_INDEX] && customValue.length() == 0) {
                    Toast.makeText(getApplicationContext(), "기타 가치를 입력하고 추가를 눌러주세요", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (saving) return;
                if (nodeId == -1) {
                    finishWithResult();
                } else {
                    saveToDb();
                }
            }
        });
    }

    void loadNodeInfo() {
        if (nodeId == -1) return;

        AppDatabase.IO.execute(() -> {
            WorldDao dao = AppDatabase.get(getApplicationContext()).worldDao();
            NodeEntity node = dao.getNode(nodeId);
            boolean isMainNode = node != null && node.parentNodeId == null;
            RetrospectEntity saved = isMainNode ? dao.getRetrospect(nodeId) : null;
            RetrospectEntity draft = saved != null && saved.isDraft ? saved : null;

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (!isMainNode) return;
                btnDone.setText("월드 종료");
                btnDraft.setVisibility(View.VISIBLE);
                if (draft != null) {
                    applySaved(chipsFromValues(draft), draft.customValue,
                            draft.gain, draft.hardship, draft.satisfaction);
                }
            });
        });
    }

    void applySaved(boolean[] savedChips, String savedCustom, String savedGain,
                    String savedHardship, int savedSatisfaction) {
        if (savedChips != null) {
            for (int i = 0; i < chipSelected.length; i++) {
                if (chipSelected[i]) toggleChip(i);
            }
            for (int i = 0; i < savedChips.length && i < chipSelected.length; i++) {
                if (savedChips[i]) toggleChip(i);
            }
        }
        if (savedCustom != null && savedCustom.length() > 0 && chipSelected[ETC_INDEX]) {
            customValue = savedCustom;
            chips[ETC_INDEX].setText(savedCustom);
            etCustomValue.setText(savedCustom);
            layoutCustomValue.setVisibility(View.GONE);
        }

        if (savedGain != null) etGain.setText(savedGain);
        if (savedHardship != null) etHardship.setText(savedHardship);

        sbSatisfaction.setProgress(savedSatisfaction);
        tvLevel.setText("Lv." + savedSatisfaction);
    }

    RetrospectEntity buildRetrospect() {
        RetrospectEntity r = new RetrospectEntity();
        r.nodeId = nodeId;
        r.values = selectedValues();
        r.customValue = chipSelected[ETC_INDEX] ? customValue : "";
        r.gain = etGain.getText().toString();
        r.hardship = etHardship.getText().toString();
        r.loss = "";
        r.satisfaction = sbSatisfaction.getProgress();
        return r;
    }

    void saveDraft() {
        if (saving || nodeId == -1) return;
        saving = true;
        btnDraft.setEnabled(false);
        btnDone.setEnabled(false);

        RetrospectEntity r = buildRetrospect();
        AppDatabase.IO.execute(() -> {
            Boolean result;
            try {
                result = AppDatabase.get(getApplicationContext()).worldDao()
                        .saveRetrospectDraft(r, System.currentTimeMillis());
            } catch (Exception e) {
                result = null;
            }
            Boolean saved = result;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                saving = false;
                btnDraft.setEnabled(true);
                btnDone.setEnabled(true);
                if (saved == null) {
                    Toast.makeText(this, "임시저장하지 못했어요. 다시 시도해주세요.", Toast.LENGTH_SHORT).show();
                } else if (!saved) {
                    Toast.makeText(this, "이미 작성 완료된 회고예요.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "임시저장되었어요", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    void saveToDb() {
        saving = true;
        btnDone.setEnabled(false);
        btnDraft.setEnabled(false);

        RetrospectEntity r = buildRetrospect();

        AppDatabase.IO.execute(() -> {
            boolean ok;
            long finished = -1;
            try {
                finished = AppDatabase.get(getApplicationContext()).worldDao()
                        .saveRetrospectAndFinishWorldIfMain(r, System.currentTimeMillis());
                ok = true;
            } catch (Exception e) {
                ok = false;
            }
            boolean saved = ok;
            long finishedWorldId = finished;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (!saved) {
                    saving = false;
                    btnDone.setEnabled(true);
                    btnDraft.setEnabled(true);
                    Toast.makeText(this, "회고를 저장하지 못했어요. 다시 시도해주세요.", Toast.LENGTH_SHORT).show();
                    return;
                }
                CompareSummaryRepository.regenerateInBackground(getApplicationContext(), nodeId);
                if (finishedWorldId != -1) {
                    finishWorld(finishedWorldId);
                } else {
                    finishWithResult();
                }
            });
        });
    }

    void finishWorld(long worldId) {
        Toast.makeText(getApplicationContext(), "세계가 종료되었어요", Toast.LENGTH_SHORT).show();

        android.content.Context app = getApplicationContext();
        AppDatabase.IO.execute(() -> {
            try {
                SummaryCardGenerator.generateAndSave(AppDatabase.get(app).worldDao(), worldId);
            } catch (Exception ignored) {
            }
        });

        Intent outIntent = new Intent();
        outIntent.putExtra(EXTRA_FINISHED_WORLD_ID, worldId);
        setResult(RESULT_WORLD_FINISHED, outIntent);
        finish();
    }

    void finishWithResult() {
        Toast.makeText(getApplicationContext(), "회고가 저장되었어요", Toast.LENGTH_SHORT).show();

        Intent outIntent = new Intent();
        outIntent.putExtra("chipSelected", chipSelected);
        outIntent.putExtra("customValue", customValue);
        outIntent.putExtra("gainText", etGain.getText().toString());
        outIntent.putExtra("hardshipText", etHardship.getText().toString());
        outIntent.putExtra("satisfaction", sbSatisfaction.getProgress());
        setResult(RESULT_OK, outIntent);
        finish();
    }
    List<String> selectedValues() {
        List<String> values = new ArrayList<>();
        for (int i = 0; i < chipSelected.length; i++) {
            if (!chipSelected[i]) continue;
            values.add(i == ETC_INDEX ? customValue : VALUE_LABELS[i]);
        }
        return values;
    }
    static boolean[] chipsFromValues(RetrospectEntity r) {
        boolean[] selected = new boolean[VALUE_LABELS.length];
        for (String value : r.values) {
            boolean matched = false;
            if (!(r.customValue.length() > 0 && value.equals(r.customValue))) {
                for (int i = 0; i < ETC_INDEX; i++) {
                    if (VALUE_LABELS[i].equals(value)) {
                        selected[i] = true;
                        matched = true;
                        break;
                    }
                }
            }
            if (!matched) selected[ETC_INDEX] = true;
        }
        return selected;
    }

    void toggleChip(int index) {
        if (chipSelected[index]) {
            chipSelected[index] = false;
            selectedCount--;
            chips[index].setBackgroundResource(R.drawable.bg_retro_chip_off);

            if (index == ETC_INDEX) {
                layoutCustomValue.setVisibility(View.GONE);
                customValue = "";
                etCustomValue.setText("");
                chips[ETC_INDEX].setText("기타");
            }
        } else {
            if (selectedCount >= 3) {
                Toast.makeText(getApplicationContext(), "가치는 최대 3개까지 선택할 수 있어요", Toast.LENGTH_SHORT).show();
                return;
            }
            chipSelected[index] = true;
            selectedCount++;
            chips[index].setBackgroundResource(R.drawable.bg_retro_chip_on);

            if (index == ETC_INDEX) {
                layoutCustomValue.setVisibility(View.VISIBLE);
            }
        }
    }

    void setupPastAnswer(final TextView tvPast, final TextView tvMore, String answer) {
        if (answer == null || answer.length() == 0) {
            tvPast.setText("작성한 답변이 없어요");
            tvMore.setVisibility(View.GONE);
            return;
        }

        tvPast.setText(answer);

        if (answer.length() <= 30) {
            tvMore.setVisibility(View.GONE);
        }

        tvMore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (tvPast.getMaxLines() == 2) {
                    tvPast.setMaxLines(100);
                    tvMore.setText("접기");
                } else {
                    tvPast.setMaxLines(2);
                    tvMore.setText("...더보기");
                }
            }
        });
    }
}