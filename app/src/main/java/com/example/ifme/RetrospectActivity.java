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

import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.RetrospectEntity;

import java.util.ArrayList;
import java.util.List;

import com.example.ifme.data.NodeEntity;

public class RetrospectActivity extends AppCompatActivity {

    public static final String EXTRA_NODE_ID = "nodeId";

    static final String[] VALUE_LABELS = { "안정", "성장", "전문성", "도전", "인정",
            "자유", "관계", "여유", "의미", "기타" };

    long nodeId = -1;
    boolean saving = false;
    Button btnDone;

    // STEP 1 가치 칩 10개 (마지막 10번째가 "기타")
    Integer[] chipIds = { R.id.chip1, R.id.chip2, R.id.chip3, R.id.chip4, R.id.chip5,
            R.id.chip6, R.id.chip7, R.id.chip8, R.id.chip9, R.id.chip10 };
    TextView[] chips = new TextView[10];
    boolean[] chipSelected = new boolean[10];
    int selectedCount = 0;
    static final int ETC_INDEX = 9; // "기타" 칩 번호

    // 기타 직접 입력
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

        // 칩 10개 찾기 + 클릭 설정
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

        // 기타 → "추가" 버튼
        btnAddValue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String text = etCustomValue.getText().toString().trim();
                if (text.length() == 0) {
                    Toast.makeText(getApplicationContext(), "가치를 입력해주세요", Toast.LENGTH_SHORT).show();
                    return;
                }
                customValue = text;
                chips[ETC_INDEX].setText(text);          // "기타" 칩이 입력한 글자로 바뀜
                layoutCustomValue.setVisibility(View.GONE);
            }
        });

        // 노드 선택 화면에서 넘겨준 값 받기
        Intent intent = getIntent();
        nodeId = intent.getLongExtra(EXTRA_NODE_ID, -1);
        updateDoneButtonText();
        String vsTitle = intent.getStringExtra("vsTitle");
        String nodeTitle = intent.getStringExtra("nodeTitle");
        String pastExpect = intent.getStringExtra("pastExpect");
        String pastWorry = intent.getStringExtra("pastWorry");

        if (vsTitle != null) tvVsTitle.setText(vsTitle);
        if (nodeTitle != null) tvNodeTitle.setText(nodeTitle);

        // STEP 2~3: 과거 답변 + 더보기
        setupPastAnswer((TextView) findViewById(R.id.tv_past_gain), (TextView) findViewById(R.id.tv_more_gain), pastExpect);
        setupPastAnswer((TextView) findViewById(R.id.tv_past_hardship), (TextView) findViewById(R.id.tv_more_hardship), pastWorry);

        // 회고 수정하기로 들어온 경우: 전에 썼던 내용 채우기
        boolean[] savedChips = intent.getBooleanArrayExtra("chipSelected");
        if (savedChips != null) {
            for (int i = 0; i < savedChips.length; i++) {
                if (savedChips[i]) {
                    toggleChip(i);
                }
            }
        }
        String savedCustom = intent.getStringExtra("customValue");
        if (savedCustom != null && savedCustom.length() > 0 && chipSelected[ETC_INDEX]) {
            customValue = savedCustom;
            chips[ETC_INDEX].setText(savedCustom);
            etCustomValue.setText(savedCustom);
            layoutCustomValue.setVisibility(View.GONE);
        }

        String savedGain = intent.getStringExtra("gainText");
        String savedHardship = intent.getStringExtra("hardshipText");
        if (savedGain != null) etGain.setText(savedGain);
        if (savedHardship != null) etHardship.setText(savedHardship);

        int savedSatisfaction = intent.getIntExtra("satisfaction", 7);
        sbSatisfaction.setProgress(savedSatisfaction);
        tvLevel.setText("Lv." + savedSatisfaction);

        // STEP 4: 만족도 슬라이더 (Lv.0 ~ Lv.10)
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

        // 뒤로 가기
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // 작성 완료 → 쓴 내용을 노드 선택 화면으로 돌려주기
        btnDone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 기타를 골랐는데 입력을 안 했으면 막기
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

    // 메인 노드일 때만 버튼을 "월드 종료"로 바꾸기
    void updateDoneButtonText() {
        if (nodeId == -1) return;   // DB 없는 테스트 모드는 기존 텍스트 유지

        AppDatabase.IO.execute(() -> {
            NodeEntity node = AppDatabase.get(getApplicationContext())
                    .worldDao().getNode(nodeId);
            boolean isMainNode = node != null && node.parentNodeId == null;

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (isMainNode) btnDone.setText("월드 종료");
            });
        });
    }
    void saveToDb() {
        saving = true;
        btnDone.setEnabled(false);

        RetrospectEntity r = new RetrospectEntity();
        r.nodeId = nodeId;
        r.values = selectedValues();
        r.customValue = chipSelected[ETC_INDEX] ? customValue : "";
        r.gain = etGain.getText().toString();
        r.hardship = etHardship.getText().toString();
        r.loss = ""; // "포기하거나 잃은 것" 항목 삭제됨 (DB 구조는 유지)
        r.satisfaction = sbSatisfaction.getProgress();

        AppDatabase.IO.execute(() -> {
            boolean ok;
            try {
                AppDatabase.get(getApplicationContext()).worldDao()
                        .saveRetrospect(r, System.currentTimeMillis());
                ok = true;
            } catch (Exception e) {
                ok = false;
            }
            boolean saved = ok;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (!saved) {
                    saving = false;
                    btnDone.setEnabled(true);
                    Toast.makeText(this, "회고를 저장하지 못했어요. 다시 시도해주세요.", Toast.LENGTH_SHORT).show();
                    return;
                }
                finishWithResult();
            });
        });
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

    // 칩 하나를 선택하거나 해제
    void toggleChip(int index) {
        if (chipSelected[index]) {
            // 해제
            chipSelected[index] = false;
            selectedCount--;
            chips[index].setBackgroundResource(R.drawable.bg_retro_chip_off);

            if (index == ETC_INDEX) {
                // 기타 해제 → 입력칸 숨기고 원래대로
                layoutCustomValue.setVisibility(View.GONE);
                customValue = "";
                etCustomValue.setText("");
                chips[ETC_INDEX].setText("기타");
            }
        } else {
            // 선택
            if (selectedCount >= 3) {
                Toast.makeText(getApplicationContext(), "가치는 최대 3개까지 선택할 수 있어요", Toast.LENGTH_SHORT).show();
                return;
            }
            chipSelected[index] = true;
            selectedCount++;
            chips[index].setBackgroundResource(R.drawable.bg_retro_chip_on);

            if (index == ETC_INDEX) {
                // 기타 선택 → 입력칸 보이기
                layoutCustomValue.setVisibility(View.VISIBLE);
            }
        }
    }

    // 과거 답변 보여주기 + 더보기를 누르면 펼치기/접기
    void setupPastAnswer(final TextView tvPast, final TextView tvMore, String answer) {
        if (answer == null || answer.length() == 0) {
            tvPast.setText("작성한 답변이 없어요");
            tvMore.setVisibility(View.GONE);
            return;
        }

        tvPast.setText(answer);

        // 글이 짧으면 더보기 숨기기
        if (answer.length() <= 30) {
            tvMore.setVisibility(View.GONE);
        }

        tvMore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (tvPast.getMaxLines() == 2) {
                    tvPast.setMaxLines(100);   // 전체 펼치기
                    tvMore.setText("접기");
                } else {
                    tvPast.setMaxLines(2);     // 다시 2줄로
                    tvMore.setText("...더보기");
                }
            }
        });
    }
}