package com.example.ifme;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.widget.EditText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.NodeEntity;
import com.example.ifme.data.WorldDao;
import com.example.ifme.data.WorldEntity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.List;

/** 새 세계 만들기 → 메인 노드 2단계 작성 → "세계 생성하기" 를 누르면 DB에 저장되는지 확인. */
@RunWith(AndroidJUnit4.class)
public class CreateWorldSaveTest {

    // 테스트마다 빈 메모리 DB를 사용하고, 끝나면 버림 (ifme.db 파일은 건드리지 않음)
    @Before
    public void useInMemoryDb() {
        AppDatabase.useInMemoryForTesting(ApplicationProvider.getApplicationContext());
    }

    @After
    public void closeDb() {
        AppDatabase.resetForTesting();
    }

    @Test
    public void tests_useInMemoryDb_notRealFile() {
        Context context = ApplicationProvider.getApplicationContext();
        AppDatabase.get(context).worldDao().getAllWorlds(); // DB를 실제로 열어 봄
        // 메모리 DB는 파일 이름이 없음
        assertNull(AppDatabase.get(context).getOpenHelper().getDatabaseName());
        // 테스트는 실제 앱과 다른 패키지에서 실행됨
        assertEquals("com.example.ifme.uitest", context.getPackageName());
    }

    @Test
    public void finalButton_savesWorldAndMainNodes() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        WorldDao dao = AppDatabase.get(context).worldDao();
        String title = "테스트 세계 " + System.nanoTime();

        Intent intent = new Intent(context, CreateMainNodeActivity.class);
        intent.putExtra("worldTitle", title);
        intent.putExtra("choice1", "취업하기");
        intent.putExtra("choice2", "대학원 진학하기");
        intent.putExtra("periodValue", 6);
        intent.putExtra("periodUnit", "개월");

        try (ActivityScenario<CreateMainNodeActivity> scenario = ActivityScenario.launch(intent)) {
            // 1단계: 선택지1
            scenario.onActivity(a -> {
                a.findViewById(R.id.chip_stability).performClick();
                a.findViewById(R.id.chip_growth).performClick();
                ((EditText) a.findViewById(R.id.et_expect)).setText("기대1");
                ((EditText) a.findViewById(R.id.et_worry)).setText("걱정1");
                ((EditText) a.findViewById(R.id.et_give_up)).setText("포기1");
                a.findViewById(R.id.btn_main_node_next).performClick();
            });
            // 2단계: 선택지2 → 세계 생성하기
            scenario.onActivity(a -> {
                a.findViewById(R.id.chip_expertise).performClick();
                ((EditText) a.findViewById(R.id.et_expect)).setText("기대2");
                ((EditText) a.findViewById(R.id.et_worry)).setText("걱정2");
                ((EditText) a.findViewById(R.id.et_give_up)).setText("포기2");
                a.findViewById(R.id.btn_main_node_next).performClick();
            });

            // 백그라운드 저장이 끝날 때까지 대기
            WorldEntity saved = null;
            for (int i = 0; i < 50 && saved == null; i++) {
                Thread.sleep(100);
                saved = findByTitle(dao.getAllWorlds(), title);
            }
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();

            assertNotNull("세계가 DB에 저장되어야 함", saved);
            assertEquals("취업하기", saved.choice1);
            assertEquals("대학원 진학하기", saved.choice2);
            assertEquals(6, saved.periodValue);
            assertEquals("개월", saved.periodUnit);
            assertTrue(saved.createdAt > 0);

            List<NodeEntity> nodes = dao.getNodes(saved.id);
            assertEquals(2, nodes.size());

            NodeEntity n1 = nodes.get(0);
            assertEquals("취업하기", n1.title);
            assertTrue(n1.isLeft);
            assertNull(n1.parentNodeId);
            assertEquals(Arrays.asList("안정", "성장"), n1.values);
            assertEquals("기대1", n1.expect);
            assertEquals("걱정1", n1.worry);
            assertEquals("포기1", n1.giveUp);
            assertEquals(7, n1.satisfaction);

            NodeEntity n2 = nodes.get(1);
            assertEquals("대학원 진학하기", n2.title);
            assertTrue(!n2.isLeft);
            assertEquals(Arrays.asList("전문성"), n2.values);
            assertEquals("기대2", n2.expect);
        }
    }

    @Test
    public void myWorld_showsWorldsFromDb() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        WorldDao dao = AppDatabase.get(context).worldDao();
        String title = "목록 테스트 " + System.nanoTime();

        WorldEntity world = new WorldEntity();
        world.title = title;
        world.choice1 = "A";
        world.choice2 = "B";
        world.periodValue = 1;
        world.periodUnit = "년";
        world.createdAt = System.currentTimeMillis();
        dao.insertWorldWithMainNodes(world, new NodeEntity(), new NodeEntity());

        try (ActivityScenario<MyWorldActivity> scenario = ActivityScenario.launch(MyWorldActivity.class)) {
            // 최신순 정렬이므로 방금 넣은 세계가 첫 번째 카드여야 함
            final String[] shown = new String[3];
            for (int i = 0; i < 50 && !title.equals(shown[0]); i++) {
                Thread.sleep(100);
                scenario.onActivity(a -> {
                    androidx.recyclerview.widget.RecyclerView rv = a.findViewById(R.id.rv_world);
                    androidx.recyclerview.widget.RecyclerView.ViewHolder vh =
                            rv.findViewHolderForAdapterPosition(0);
                    if (vh == null) return;
                    shown[0] = ((android.widget.TextView) vh.itemView.findViewById(R.id.tv_title)).getText().toString();
                    shown[1] = ((android.widget.TextView) vh.itemView.findViewById(R.id.tv_subtitle)).getText().toString();
                    shown[2] = ((android.widget.TextView) vh.itemView.findViewById(R.id.tv_node_count)).getText().toString();
                });
            }
            assertEquals(title, shown[0]);
            assertEquals("A vs B", shown[1]);
            assertEquals("노드 수 · 2개", shown[2]);
        }
    }

    /** 내 월드 첫 카드를 누르면 그 세계의 트리 화면이 열리고, DB의 제목과 메인 노드가 보여야 함. */
    @Test
    public void myWorldCard_opensTreeWithDbNodes() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        WorldDao dao = AppDatabase.get(context).worldDao();
        String title = "트리 테스트 " + System.nanoTime();

        WorldEntity world = new WorldEntity();
        world.title = title;
        world.choice1 = "왼쪽 선택";
        world.choice2 = "오른쪽 선택";
        world.createdAt = System.currentTimeMillis();
        NodeEntity n1 = new NodeEntity();
        n1.title = "왼쪽 선택";
        NodeEntity n2 = new NodeEntity();
        n2.title = "오른쪽 선택";
        dao.insertWorldWithMainNodes(world, n1, n2);

        try (ActivityScenario<MyWorldActivity> scenario = ActivityScenario.launch(MyWorldActivity.class)) {
            boolean[] clicked = {false};
            for (int i = 0; i < 50 && !clicked[0]; i++) {
                Thread.sleep(100);
                scenario.onActivity(a -> {
                    androidx.recyclerview.widget.RecyclerView rv = a.findViewById(R.id.rv_world);
                    androidx.recyclerview.widget.RecyclerView.ViewHolder vh =
                            rv.findViewHolderForAdapterPosition(0);
                    if (vh == null) return;
                    String t = ((android.widget.TextView) vh.itemView.findViewById(R.id.tv_title)).getText().toString();
                    if (title.equals(t)) {
                        vh.itemView.performClick();
                        clicked[0] = true;
                    }
                });
            }
            assertTrue("카드를 찾아 눌러야 함", clicked[0]);

            TreeActivity tree = waitForResumed(TreeActivity.class);
            assertNotNull("트리 화면이 열려야 함", tree);
            assertTreeShows(tree, title, "왼쪽 선택", "오른쪽 선택");
        }
    }

    /** 세계 생성을 마치면 홈이 아니라 방금 만든 세계의 트리 화면으로 가야 함. */
    @Test
    public void createWorld_movesToItsTree() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        String title = "생성 이동 테스트 " + System.nanoTime();

        Intent intent = new Intent(context, CreateMainNodeActivity.class);
        intent.putExtra("worldTitle", title);
        intent.putExtra("choice1", "첫째");
        intent.putExtra("choice2", "둘째");
        intent.putExtra("periodValue", 3);
        intent.putExtra("periodUnit", "주");

        try (ActivityScenario<CreateMainNodeActivity> scenario = ActivityScenario.launch(intent)) {
            for (int step = 0; step < 2; step++) {
                scenario.onActivity(a -> {
                    a.findViewById(R.id.chip_meaning).performClick();
                    ((EditText) a.findViewById(R.id.et_expect)).setText("e");
                    ((EditText) a.findViewById(R.id.et_worry)).setText("w");
                    ((EditText) a.findViewById(R.id.et_give_up)).setText("g");
                    a.findViewById(R.id.btn_main_node_next).performClick();
                });
            }
            TreeActivity tree = waitForResumed(TreeActivity.class);
            assertNotNull("생성 후 트리 화면이 열려야 함", tree);
            assertTreeShows(tree, title, "첫째", "둘째");
        }
    }

    /**
     * 트리 → 노드 누르기 → 노드 선택 화면(누른 노드 카드부터) → '선택' → 트리에 '+' 표시
     * → '+' → 노드 생성 화면 입력 → DB 저장 + 트리에 표시, 다시 열어도 유지.
     */
    @Test
    public void treeNodeTap_opensNodeSelect_thenAddChildIsSaved() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        WorldDao dao = AppDatabase.get(context).worldDao();

        WorldEntity world = new WorldEntity();
        world.title = "노드 선택 테스트 " + System.nanoTime();
        world.createdAt = System.currentTimeMillis();
        NodeEntity m1 = new NodeEntity();
        m1.title = "메인1";
        m1.values = Arrays.asList("안정");
        m1.expect = "기대1";
        NodeEntity m2 = new NodeEntity();
        m2.title = "메인2";
        m2.values = Arrays.asList("성장", "자유");
        m2.expect = "기대2";
        m2.giveUp = "포기2";
        m2.satisfaction = 4;
        long worldId = dao.insertWorldWithMainNodes(world, m1, m2);
        long main2Id = dao.getNodes(worldId).get(1).id;

        Intent open = new Intent(context, TreeActivity.class);
        open.putExtra(TreeActivity.EXTRA_WORLD_ID, worldId);

        try (ActivityScenario<TreeActivity> scenario = ActivityScenario.launch(open)) {
            TreeActivity tree = waitForResumed(TreeActivity.class);
            assertTreeShows(tree, world.title, "메인1", "메인2");

            // 1) 오른쪽 메인 노드(메인2) 누르기 → 노드 선택 화면
            runOnMain(() -> findCard(tree.findViewById(R.id.treeContainer), "메인2").performClick());
            NodeSelectActivity select = waitForResumed(NodeSelectActivity.class);
            assertNotNull("노드 선택 화면이 열려야 함", select);

            String[] shown = new String[6];
            for (int i = 0; i < 30 && !"메인2".equals(shown[1]); i++) {
                Thread.sleep(100);
                runOnMain(() -> {
                    androidx.viewpager2.widget.ViewPager2 vp = select.findViewById(R.id.vp_node_cards);
                    if (vp.getAdapter() == null) return;
                    androidx.recyclerview.widget.RecyclerView rv =
                            (androidx.recyclerview.widget.RecyclerView) vp.getChildAt(0);
                    androidx.recyclerview.widget.RecyclerView.ViewHolder vh =
                            rv.findViewHolderForAdapterPosition(vp.getCurrentItem());
                    if (vh == null) return;
                    shown[0] = text(select.getWindow().getDecorView(), R.id.tv_world_title);
                    shown[1] = text(vh.itemView, R.id.tv_title);
                    shown[2] = text(vh.itemView, R.id.tv_expect);
                    shown[3] = text(vh.itemView, R.id.tv_give_up);
                    shown[4] = text(vh.itemView, R.id.tv_satisfaction);
                    shown[5] = vp.getCurrentItem() + "/" + vp.getAdapter().getItemCount();
                });
            }
            assertEquals(world.title, shown[0]);
            assertEquals("메인2", shown[1]);   // 누른 노드의 카드부터 보여야 함
            assertEquals("기대2", shown[2]);
            assertEquals("포기2", shown[3]);
            assertEquals("4/10", shown[4]);
            assertEquals("1/2", shown[5]);     // 형제 노드 2장 중 두 번째

            // 2) '선택' → 뒤로 가기 → 트리에 '+' 버튼 표시
            runOnMain(() -> select.findViewById(R.id.btn_primary).performClick());
            runOnMain(select::finish);
            waitForResumed(TreeActivity.class);
            android.view.View[] plus = {null};
            for (int i = 0; i < 30 && plus[0] == null; i++) {
                Thread.sleep(100);
                // 선택하면 형제 두 노드 모두 아래에 '+' 가 생기므로, 메인2 카드 아래의 '+' 를 고름
                runOnMain(() -> {
                    android.view.ViewGroup c = tree.findViewById(R.id.treeContainer);
                    plus[0] = findPlusUnder(c, findCard(c, "메인2"));
                });
            }
            assertNotNull("선택 후 '+' 버튼이 보여야 함", plus[0]);

            // 3) '+' → 노드 생성 화면 입력 → 완료
            runOnMain(() -> plus[0].performClick());
            NodeCreateActivity create = waitForResumed(NodeCreateActivity.class);
            assertNotNull("노드 생성 화면이 열려야 함", create);
            runOnMain(() -> {
                ((EditText) create.findViewById(R.id.etNodeTitle)).setText("하위 노드");
                ((EditText) create.findViewById(R.id.etExpected)).setText("하위 기대");
                create.findViewById(R.id.btnComplete).performClick();
            });
            waitForResumed(TreeActivity.class);
            assertTreeShows(tree, world.title, "메인1", "메인2", "하위 노드");
        }

        List<NodeEntity> nodes = dao.getNodes(worldId);
        assertEquals(3, nodes.size());
        NodeEntity child = nodes.get(2);
        assertEquals("하위 노드", child.title);
        assertEquals(Long.valueOf(main2Id), child.parentNodeId);
        assertEquals("하위 기대", child.expect);

        // 트리를 새로 열어도 하위 노드가 남아 있어야 함
        try (ActivityScenario<TreeActivity> again = ActivityScenario.launch(open)) {
            assertTreeShows(waitForResumed(TreeActivity.class), world.title, "메인1", "메인2", "하위 노드");
        }
    }

    private static void runOnMain(Runnable r) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(r);
    }

    private static String text(android.view.View root, int id) {
        return ((android.widget.TextView) root.findViewById(id)).getText().toString();
    }

    // 트리에서 제목이 title 인 노드 카드(LinearLayout) 찾기
    private static android.view.View findCard(android.view.ViewGroup container, String title) {
        for (int i = 0; i < container.getChildCount(); i++) {
            android.view.View v = container.getChildAt(i);
            if (v instanceof android.widget.LinearLayout) {
                android.widget.LinearLayout card = (android.widget.LinearLayout) v;
                for (int j = 0; j < card.getChildCount(); j++) {
                    android.view.View c = card.getChildAt(j);
                    if (c instanceof android.widget.TextView
                            && title.contentEquals(((android.widget.TextView) c).getText())) return card;
                }
            }
        }
        throw new AssertionError("노드 카드를 찾을 수 없음: " + title);
    }

    // card 의 가로 범위 안에 있고 card 보다 아래에 있는 '+' 버튼 찾기
    private static android.view.View findPlusUnder(android.view.ViewGroup container, android.view.View card) {
        for (int i = 0; i < container.getChildCount(); i++) {
            android.view.View v = container.getChildAt(i);
            if (!(v instanceof android.widget.TextView)
                    || !"+".contentEquals(((android.widget.TextView) v).getText())) continue;
            float cx = v.getLeft() + v.getWidth() / 2f;
            if (cx >= card.getLeft() && cx <= card.getRight() && v.getTop() >= card.getBottom()) return v;
        }
        return null;
    }

    private static <T extends android.app.Activity> T waitForResumed(Class<T> type) throws Exception {
        final Object[] found = {null};
        for (int i = 0; i < 50 && found[0] == null; i++) {
            Thread.sleep(100);
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                for (android.app.Activity a : androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
                        .getInstance().getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED)) {
                    if (type.isInstance(a)) found[0] = a;
                }
            });
        }
        return type.cast(found[0]);
    }

    // 트리 화면에 세계 제목과 노드 제목들이 그려졌는지 확인 (DB 로딩이 비동기라 잠시 기다림)
    private static void assertTreeShows(TreeActivity tree, String worldTitle, String... nodeTitles)
            throws Exception {
        String[] texts = {""};
        for (int i = 0; i < 50; i++) {
            Thread.sleep(100);
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
                StringBuilder sb = new StringBuilder();
                collectTexts(tree.findViewById(R.id.treeContainer), sb);
                texts[0] = ((android.widget.TextView) tree.findViewById(R.id.tvWorldTitle)).getText()
                        + "|" + sb;
            });
            boolean ok = texts[0].startsWith(worldTitle + "|");
            for (String t : nodeTitles) ok &= texts[0].contains("[" + t + "]");
            if (ok) return;
        }
        throw new AssertionError("트리 화면 내용이 다름: " + texts[0]);
    }

    private static void collectTexts(android.view.View v, StringBuilder sb) {
        if (v instanceof android.widget.TextView) {
            sb.append('[').append(((android.widget.TextView) v).getText()).append(']');
        } else if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectTexts(g.getChildAt(i), sb);
        }
    }

    private static WorldEntity findByTitle(List<WorldEntity> worlds, String title) {
        for (WorldEntity w : worlds) if (w.title.equals(title)) return w;
        return null;
    }
}
