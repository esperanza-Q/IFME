package com.example.ifme;


import android.content.Intent;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import androidx.core.content.res.ResourcesCompat;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.NodeEntity;
import com.example.ifme.data.WorldDao;
import com.example.ifme.data.WorldEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import androidx.core.view.WindowCompat;

public class TreeActivity extends AppCompatActivity {

    public static final String EXTRA_WORLD_ID = "worldId";

    private long worldId = -1;
    private String worldTitleText = "";

    private final ActivityResultLauncher<Intent> nodeSelectLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RetrospectActivity.RESULT_WORLD_FINISHED) {
                            openWorldResultAndClose(result.getData());
                            return;
                        }
                        if (worldId != -1) loadTreeFromDb(worldId, findViewById(R.id.tvWorldTitle));
                    });

    private void openWorldResultAndClose(Intent data) {
        long finishedId = data == null ? -1
                : data.getLongExtra(RetrospectActivity.EXTRA_FINISHED_WORLD_ID, worldId);
        Intent intent = new Intent(this, WorldResultActivity.class);
        if (finishedId != -1) intent.putExtra(WorldResultActivity.EXTRA_WORLD_ID, finishedId);
        startActivity(intent);
        finish();
    }

    private ZoomableTreeLayout viewport;
    private FrameLayout treeContainer;
    private TreeConnectionView treeConnections;

    private TreeLayoutManager.Node rootNode;
    private TreeLayoutManager.Node selectedNode;
    private TreeLayoutManager.Result lastLayout;

    private final Set<TreeLayoutManager.Node> expandedPairs =
            Collections.newSetFromMap(new IdentityHashMap<TreeLayoutManager.Node, Boolean>());
    private final Map<TreeLayoutManager.Node, View> nodeViews = new IdentityHashMap<>();
    private int newNodeCount = 0;

    private int cardWidth;
    private int cardHeight;
    private int rootSize;
    private int plusSize;


    private boolean worldFinished = false;

    private TreeLayoutManager.Node pendingParent;
    private boolean pendingIsLeft;

    private final ActivityResultLauncher<Intent> nodeCreateLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() != RESULT_OK
                                || result.getData() == null) {
                            return;
                        }

                        Intent data = result.getData();
                        String title = data.getStringExtra("nodeTitle");

                        if (pendingParent == null || title == null
                                || title.trim().isEmpty()) {
                            return;
                        }

                        TreeLayoutManager.Node parent = pendingParent;
                        boolean isLeft = pendingIsLeft;
                        pendingParent = null;

                        if (worldId == -1) {
                            if (addChild(parent, isLeft, title) != null) renderTree();
                            return;
                        }
                        saveChildNode(parent, isLeft, data);
                    }
            );



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_tree);
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.treeRoot), (view, insets) -> {
                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            bars.bottom
                    );

                    return insets;
                }
        );

        viewport = findViewById(R.id.zoomableTree);
        treeContainer = findViewById(R.id.treeContainer);
        treeConnections = findViewById(R.id.treeConnections);

        findViewById(R.id.btnTreeBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnTestResult).setOnClickListener(v -> {
            Intent intent = new Intent(this, WorldSummaryCardActivity.class);
            if (worldId != -1) intent.putExtra(WorldSummaryCardActivity.EXTRA_WORLD_ID, worldId);
            startActivity(intent);
        });

        TextView worldTitle = findViewById(R.id.tvWorldTitle);
        worldTitle.setTypeface(
                ResourcesCompat.getFont(this, R.font.pretendard_semibold)
        );
        worldId = getIntent().getLongExtra(EXTRA_WORLD_ID, -1);
        if (worldId != -1) {
            findViewById(R.id.btnTestResult).setVisibility(View.GONE);
            worldTitle.setText("");
            loadTreeFromDb(worldId, worldTitle);
            return;
        }

        String suppliedWorldTitle = getIntent().getStringExtra("worldTitle");
        worldTitle.setText(suppliedWorldTitle == null ? "세계 제목" : suppliedWorldTitle);

        String first = getIntent().getStringExtra("choice1");
        String second = getIntent().getStringExtra("choice2");

        if (first == null) first = "취업하기";
        if (second == null) second = "대학원 진학하기";

        rootNode = new TreeLayoutManager.Node("root", "me");
        addChild(rootNode, true, first);
        addChild(rootNode, false, second);

        viewport.post(this::renderTree);
    }

    private void loadTreeFromDb(long worldId, TextView worldTitle) {
        AppDatabase.IO.execute(() -> {
            WorldDao dao = AppDatabase.get(getApplicationContext()).worldDao();
            WorldEntity world = dao.getWorld(worldId);
            List<NodeEntity> nodes = dao.getNodes(worldId);

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (world == null) {
                    Toast.makeText(this, "세계를 찾을 수 없습니다.", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                worldTitleText = world.title;
                worldTitle.setText(world.title);
                worldFinished = world.finished;
                findViewById(R.id.btnTestResult)
                        .setVisibility(world.finished ? View.VISIBLE : View.GONE);
                rootNode = buildTree(nodes);
                viewport.post(this::renderTree);
            });
        });
    }

    private TreeLayoutManager.Node buildTree(List<NodeEntity> entities) {
        TreeLayoutManager.Node root = new TreeLayoutManager.Node("root", "me");

        Map<Long, TreeLayoutManager.Node> byId = new HashMap<>();
        for (NodeEntity e : entities) {
            byId.put(e.id, new TreeLayoutManager.Node(String.valueOf(e.id), e.title));
        }
        for (NodeEntity e : entities) {
            TreeLayoutManager.Node child = byId.get(e.id);
            TreeLayoutManager.Node parent = e.parentNodeId == null ? root : byId.get(e.parentNodeId);
            if (parent == null) continue;
            if (e.isLeft ? parent.left != null : parent.right != null) continue;
            child.parent = parent;
            if (e.isLeft) parent.left = child;
            else parent.right = child;
        }

        expandedPairs.clear();
        selectedNode = null;
        long latest = Long.MIN_VALUE;
        for (NodeEntity e : entities) {
            if (e.selectedAt == null) continue;
            TreeLayoutManager.Node n = byId.get(e.id);
            if (n == null || n.parent == null) continue;
            expandedPairs.add(n.parent);
            if (e.selectedAt > latest) {
                latest = e.selectedAt;
                selectedNode = n;
            }
        }
        return root;
    }

    private void saveChildNode(TreeLayoutManager.Node parent, boolean isLeft, Intent data) {
        if (worldFinished) return;
        if (parent == null || (isLeft ? parent.left != null : parent.right != null)) return;

        NodeEntity node = new NodeEntity();
        node.worldId = worldId;
        node.parentNodeId = parent == rootNode ? null : Long.valueOf(parent.id);
        node.isLeft = isLeft;
        node.title = data.getStringExtra("nodeTitle").trim();
        ArrayList<String> values = data.getStringArrayListExtra("nodeValues");
        if (values != null) node.values = values;
        node.expect = nonNull(data.getStringExtra("nodeExpected"));
        node.worry = nonNull(data.getStringExtra("nodeConcern"));
        node.satisfaction = data.getIntExtra("nodeSatisfaction", 7);

        AppDatabase.IO.execute(() -> {
            try {
                long newId = AppDatabase.get(getApplicationContext()).worldDao().insertNode(node);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (addChild(parent, isLeft, String.valueOf(newId), node.title) != null) {
                        renderTree();
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "노드 저장에 실패했습니다. 다시 시도해주세요.", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private static String nonNull(String s) {
        return s == null ? "" : s;
    }


    private TreeLayoutManager.Node addChild(
            TreeLayoutManager.Node parent, boolean isLeft, String title) {
        return addChild(parent, isLeft, UUID.randomUUID().toString(), title);
    }

    private TreeLayoutManager.Node addChild(
            TreeLayoutManager.Node parent, boolean isLeft, String id, String title) {
        if (parent == null || (isLeft ? parent.left != null : parent.right != null)) {
            return null;
        }
        TreeLayoutManager.Node child = new TreeLayoutManager.Node(id, title);
        child.parent = parent;
        if (isLeft) parent.left = child;
        else parent.right = child;
        return child;
    }
    private void openNodeSelect(TreeLayoutManager.Node node) {
        if (node.parent == null) return;

        List<Long> ids = new ArrayList<>();
        if (node.parent.left != null) ids.add(Long.valueOf(node.parent.left.id));
        if (node.parent.right != null) ids.add(Long.valueOf(node.parent.right.id));
        long[] nodeIds = new long[ids.size()];
        for (int i = 0; i < ids.size(); i++) nodeIds[i] = ids.get(i);

        Intent intent = new Intent(this, NodeSelectActivity.class);
        intent.putExtra(NodeSelectActivity.EXTRA_WORLD_TITLE, worldTitleText);
        intent.putExtra(NodeSelectActivity.EXTRA_NODE_IDS, nodeIds);
        intent.putExtra(NodeSelectActivity.EXTRA_START_NODE_ID, Long.parseLong(node.id));
        intent.putExtra(NodeSelectActivity.EXTRA_BRANCH_NUMBER, depthOf(node));
        nodeSelectLauncher.launch(intent);
    }

    private int depthOf(TreeLayoutManager.Node node) {
        int depth = 0;
        for (TreeLayoutManager.Node c = node; c != null && c.parent != null; c = c.parent) depth++;
        return depth;
    }

    private void showNodeSummary(TreeLayoutManager.Node node) {
        new AlertDialog.Builder(this)
                .setTitle(node.title)
                .setMessage("노드 요약 카드 화면을 대신하는 테스트입니다.")
                .setNegativeButton("닫기", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("선택하기", (dialog, which) -> {
                    selectedNode = node;
                    if (node.parent != null) expandedPairs.add(node.parent);
                    renderTree();
                })
                .show();
    }

    private void createTestNode(TreeLayoutManager.Node parent, boolean isLeft) {
        if (isLeft ? parent.left != null : parent.right != null) return;
        TreeLayoutManager.Node added = addChild(parent, isLeft,
                "새 선택지 " + (newNodeCount + 1));
        if (added != null) {
            newNodeCount++;
            renderTree();
        }
    }


    private void openNodeCreate(TreeLayoutManager.Node parent, boolean isLeft) {
        if (parent == null || worldFinished) return;

        if (isLeft ? parent.left != null : parent.right != null) return;

        pendingParent = parent;
        pendingIsLeft = isLeft;

        Intent intent = new Intent(this, NodeCreateActivity.class);
        intent.putExtra("parentNodeTitle", parent.title);
        intent.putExtra("parentNodeId", parent.id);

        nodeCreateLauncher.launch(intent);
    }


    private void renderTree() {
        if (rootNode == null) return;
        if (viewport.getWidth() <= 0 || viewport.getHeight() <= 0) return;

        float scale = viewport.getCurrentScale();
        float previousRootScreenX;
        float previousRootScreenY;
        if (lastLayout != null && lastLayout.rootPosition != null) {
            previousRootScreenX = treeContainer.getTranslationX()
                    + scale * (lastLayout.rootPosition.x + rootSize / 2f);
            previousRootScreenY = treeContainer.getTranslationY()
                    + scale * (lastLayout.rootPosition.y + rootSize / 2f);
        } else {
            previousRootScreenX = viewport.getWidth() / 2f;
            previousRootScreenY = dp(100) + dp(82) / 2f;
        }

        int vw = viewport.getWidth();
        cardWidth = Math.max(dp(100), (vw - dp(72)) / 2);
        cardHeight = dp(93);
        rootSize = dp(82);
        plusSize = dp(46);

        TreeLayoutManager.Result layout = TreeLayoutManager.calculate(
                rootNode,
                worldFinished ? Collections.<TreeLayoutManager.Node>emptySet() : expandedPairs,
                vw, viewport.getHeight(), cardWidth, cardHeight,
                rootSize, plusSize,
                dp(24), dp(100), dp(45), dp(245), dp(46), dp(24));

        treeContainer.removeAllViews();
        nodeViews.clear();
        FrameLayout.LayoutParams linesParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        treeContainer.addView(treeConnections, linesParams);

        List<TreeLayoutManager.Node> nodes = new ArrayList<>();
        collectNodes(rootNode, nodes);
        for (TreeLayoutManager.Node node : nodes) {
            TreeLayoutManager.Point p = layout.positions.get(node);
            if (p == null) continue;
            View view = buildNodeView(node);
            int width = node == rootNode ? rootSize : cardWidth;
            int height = node == rootNode ? rootSize : cardHeight;
            place(view, Math.round(p.x), Math.round(p.y), width, height);
            nodeViews.put(node, view);
        }

        List<TreeConnectionView.Connection> edges = new ArrayList<>();
        for (TreeLayoutManager.Node node : nodes) {
            if (node.parent == null) continue;
            edges.add(new TreeConnectionView.Connection(
                    nodeViews.get(node.parent), nodeViews.get(node),
                    isOnSelectedPath(node), false));
        }

        for (TreeLayoutManager.Node node : nodes) {
            TreeLayoutManager.Slots pair = layout.slots.get(node);
            if (pair == null) continue;
            if (pair.left != null) addPlus(node, true, pair.left, edges);
            if (pair.right != null) addPlus(node, false, pair.right, edges);
        }

        FrameLayout.LayoutParams containerParams =
                (FrameLayout.LayoutParams) treeContainer.getLayoutParams();
        containerParams.width = layout.contentWidth;
        containerParams.height = layout.contentHeight;
        treeContainer.setLayoutParams(containerParams);

        treeContainer.setTranslationX(previousRootScreenX
                - scale * (layout.rootPosition.x + rootSize / 2f));
        treeContainer.setTranslationY(previousRootScreenY
                - scale * (layout.rootPosition.y + rootSize / 2f));

        lastLayout = layout;
        treeConnections.setConnections(edges);
        treeConnections.invalidate();
    }

    private View buildNodeView(TreeLayoutManager.Node node) {
        if (node == rootNode) {
            TextView root = new TextView(this);
            root.setText("me");
            root.setTextColor(Color.WHITE);
            root.setTextSize(18);
            root.setTypeface(
                    ResourcesCompat.getFont(this, R.font.pretendard_semibold)
            );
            root.setGravity(Gravity.CENTER);
            root.setBackgroundResource(R.drawable.bg_tree_me);
            setOutlineSelected(root, selectedNode != null);
            return root;
        }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackgroundResource(R.drawable.bg_tree_node);
        card.setClickable(true);
        card.setFocusable(true);
        setOutlineSelected(card, isOnSelectedPath(node));
        boolean dimmed = selectedNode != null && !isOnSelectedPath(node);
        int nodeTextColor = Color.parseColor(dimmed ? "#D1D1D1" : "#FFFFFF");

        TextView label = new TextView(this);
        label.setTypeface(
                ResourcesCompat.getFont(this, R.font.pretendard_semibold)
        );
        label.setText(node.parent.left == node ? "선택지 1" : "선택지 2");
        label.setTextColor(nodeTextColor);
        label.setTextSize(14);
        label.setGravity(Gravity.CENTER);

        TextView title = new TextView(this);
        title.setText(node.title);
        title.setTextColor(nodeTextColor);
        title.setTextSize(18);
        title.setTypeface(
                ResourcesCompat.getFont(this, R.font.pretendard_semibold)
        );
        title.setGravity(Gravity.CENTER);
        title.setMaxLines(2);

        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(8);
        card.addView(label);
        card.addView(title, titleParams);
        card.setOnClickListener(v -> {
            if (worldId == -1) showNodeSummary(node);
            else openNodeSelect(node);
        });
        return card;
    }

    private void addPlus(TreeLayoutManager.Node parent, boolean isLeft,
                         TreeLayoutManager.Point slotPosition,
                         List<TreeConnectionView.Connection> edges) {
        TextView plus = new TextView(this);
        plus.setText("+");
        plus.setTextSize(28);
        plus.setTextColor(Color.WHITE);
        plus.setGravity(Gravity.CENTER);
        plus.setBackgroundResource(R.drawable.bg_tree_plus);
        plus.setContentDescription(isLeft ? "왼쪽 하위 노드 추가" : "오른쪽 하위 노드 추가");
        plus.setClickable(true);
        plus.setFocusable(true);
        place(plus, Math.round(slotPosition.x), Math.round(slotPosition.y),
                plusSize, plusSize);
        plus.setOnClickListener(v -> openNodeCreate(parent, isLeft));
        edges.add(new TreeConnectionView.Connection(
                nodeViews.get(parent), plus, isOnSelectedPath(parent), true));
    }

    private void place(View view, int x, int y, int width, int height) {
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(width, height);
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.leftMargin = x;
        params.topMargin = y;
        treeContainer.addView(view, params);
    }

    private boolean isOnSelectedPath(TreeLayoutManager.Node node) {
        for (TreeLayoutManager.Node cursor = selectedNode;
             cursor != null; cursor = cursor.parent) {
            if (cursor == node) return true;
        }
        return false;
    }

    private void collectNodes(TreeLayoutManager.Node node,
                              List<TreeLayoutManager.Node> list) {
        if (node == null) return;
        list.add(node);
        collectNodes(node.left, list);
        collectNodes(node.right, list);
    }


    private void setOutlineSelected(View view, boolean selected) {
        Drawable background = view.getBackground();

        if (!(background instanceof GradientDrawable)) {
            return;
        }

        Drawable.ConstantState state = background.getConstantState();

        if (state == null) {
            return;
        }

        GradientDrawable unique =
                (GradientDrawable) state.newDrawable().mutate();
        unique.setStroke(
                dp(2),
                Color.parseColor(selected ? "#A77CFF" : "#7682B6")
        );

        view.setBackground(unique);
    }


    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
