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
        assertNotNull("'선택'한 메인2 는 DB에 선택으로 기록돼야 함", dao.getNode(main2Id).selectedAt);

        // 트리를 새로 열어도 하위 노드가 남아 있어야 함
        try (ActivityScenario<TreeActivity> again = ActivityScenario.launch(open)) {
            assertTreeShows(waitForResumed(TreeActivity.class), world.title, "메인1", "메인2", "하위 노드");
        }
    }

    /** 홈 화면에 최근 만든 세계 3개가 최신순으로 나오고, 카드를 누르면 그 세계 트리가 열려야 함. */
    @Test
    public void home_showsRecentThreeWorlds_andOpensTree() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        WorldDao dao = AppDatabase.get(context).worldDao();
        for (int i = 1; i <= 4; i++) {
            WorldEntity w = new WorldEntity();
            w.title = "세계" + i;
            w.choice1 = "A" + i;
            w.choice2 = "B" + i;
            w.createdAt = 1000L * i; // 세계4 가 가장 최근
            NodeEntity a = new NodeEntity();
            a.title = "A" + i;
            NodeEntity b = new NodeEntity();
            b.title = "B" + i;
            dao.insertWorldWithMainNodes(w, a, b);
        }

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            List<String> titles = new java.util.ArrayList<>();
            String[] firstCard = new String[3];
            for (int i = 0; i < 50 && titles.size() < 3; i++) {
                Thread.sleep(100);
                scenario.onActivity(a -> {
                    titles.clear();
                    android.view.ViewGroup c = a.findViewById(R.id.layout_recent_worlds);
                    for (int k = 0; k < c.getChildCount(); k++) {
                        titles.add(text(c.getChildAt(k), R.id.tv_home_world_title));
                    }
                    if (c.getChildCount() > 0) {
                        firstCard[0] = text(c.getChildAt(0), R.id.tv_home_world_subtitle);
                        firstCard[1] = text(c.getChildAt(0), R.id.tv_home_world_node_count);
                        firstCard[2] = String.valueOf(a.findViewById(R.id.tv_recent_empty).getVisibility());
                    }
                });
            }
            assertEquals(Arrays.asList("세계4", "세계3", "세계2"), titles);
            assertEquals("A4 vs B4", firstCard[0]);
            assertEquals("2개", firstCard[1]);
            assertEquals(String.valueOf(android.view.View.GONE), firstCard[2]);

            scenario.onActivity(a -> ((android.view.ViewGroup) a.findViewById(R.id.layout_recent_worlds))
                    .getChildAt(0).performClick());
            TreeActivity tree = waitForResumed(TreeActivity.class);
            assertNotNull(tree);
            assertTreeShows(tree, "세계4", "A4", "B4");
        }
    }

    /** 세계가 없으면 홈에 안내 문구가 나와야 함. */
    @Test
    public void home_showsEmptyMessage_whenNoWorlds() throws Exception {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            int[] visibility = {-1};
            for (int i = 0; i < 30 && visibility[0] != android.view.View.VISIBLE; i++) {
                Thread.sleep(100);
                scenario.onActivity(a -> visibility[0] = a.findViewById(R.id.tv_recent_empty).getVisibility());
            }
            assertEquals(android.view.View.VISIBLE, visibility[0]);
        }
    }

    /**
     * '선택'을 누르면 DB에 기록되고, 트리를 다시 열어도
     * 선택 경로와 '+' 버튼, 노드 선택 화면의 '선택됨' 상태가 그대로 남아 있어야 함.
     */
    @Test
    public void nodeSelection_isSavedAndRestored() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        WorldDao dao = AppDatabase.get(context).worldDao();
        WorldEntity world = new WorldEntity();
        world.title = "선택 저장 테스트";
        world.createdAt = System.currentTimeMillis();
        NodeEntity m1 = new NodeEntity();
        m1.title = "메인1";
        NodeEntity m2 = new NodeEntity();
        m2.title = "메인2";
        long worldId = dao.insertWorldWithMainNodes(world, m1, m2);
        long main1Id = dao.getNodes(worldId).get(0).id;
        long main2Id = dao.getNodes(worldId).get(1).id;

        Intent open = new Intent(context, TreeActivity.class);
        open.putExtra(TreeActivity.EXTRA_WORLD_ID, worldId);

        // 1) 처음 열면 '+' 가 없음 → 메인1 눌러서 '선택'
        try (ActivityScenario<TreeActivity> scenario = ActivityScenario.launch(open)) {
            TreeActivity tree = waitForResumed(TreeActivity.class);
            assertTreeShows(tree, world.title, "메인1", "메인2");
            assertEquals(0, countPlus(tree));

            runOnMain(() -> findCard(tree.findViewById(R.id.treeContainer), "메인1").performClick());
            NodeSelectActivity select = waitForResumed(NodeSelectActivity.class);
            waitForCards(select);
            runOnMain(() -> select.findViewById(R.id.btn_primary).performClick());

            // DB에 기록될 때까지 대기
            NodeEntity saved = null;
            for (int i = 0; i < 50; i++) {
                Thread.sleep(100);
                saved = dao.getNode(main1Id);
                if (saved.selectedAt != null) break;
            }
            assertNotNull("선택이 DB에 저장되어야 함", saved.selectedAt);
            assertNull("형제는 선택되지 않아야 함", dao.getNode(main2Id).selectedAt);
            runOnMain(select::finish);
        }

        // 2) 트리를 새로 열면 선택 상태가 복원돼야 함 ('+' 버튼 2개: 메인1, 메인2 아래)
        try (ActivityScenario<TreeActivity> scenario = ActivityScenario.launch(open)) {
            TreeActivity tree = waitForResumed(TreeActivity.class);
            assertTreeShows(tree, world.title, "메인1", "메인2");
            int plusCount = 0;
            for (int i = 0; i < 30 && plusCount == 0; i++) {
                Thread.sleep(100);
                plusCount = countPlus(tree);
            }
            assertTrue("다시 열어도 '+' 버튼이 보여야 함", plusCount >= 2);

            // 3) 형제(메인2)를 열면 '선택됨'은 메인1 이고, 메인2 는 선택할 수 없어야 함
            runOnMain(() -> findCard(tree.findViewById(R.id.treeContainer), "메인2").performClick());
            NodeSelectActivity select = waitForResumed(NodeSelectActivity.class);
            waitForCards(select);
            String[] state = new String[3];
            runOnMain(() -> {
                androidx.viewpager2.widget.ViewPager2 vp = select.findViewById(R.id.vp_node_cards);
                androidx.recyclerview.widget.RecyclerView rv =
                        (androidx.recyclerview.widget.RecyclerView) vp.getChildAt(0);
                state[0] = text(rv.findViewHolderForAdapterPosition(0).itemView, R.id.tv_status);
                state[1] = text(rv.findViewHolderForAdapterPosition(1).itemView, R.id.tv_status);
                state[2] = String.valueOf(select.findViewById(R.id.btn_primary).isEnabled());
            });
            assertEquals("선택됨", state[0]);
            assertEquals("미선택", state[1]);
            assertEquals("false", state[2]); // 메인2 카드에서는 선택 버튼 비활성
            runOnMain(select::finish);
        }

        // 4) DB 단에서도 형제 중복 선택은 거부
        assertTrue(!dao.selectNode(main2Id, System.currentTimeMillis()));
        assertNull(dao.getNode(main2Id).selectedAt);
    }

    /** 선택한 노드에 회고를 쓰면 DB에 저장되고, 다시 열면 '회고 수정하기'로 내용이 채워지고, 수정도 저장됨. */
    @Test
    public void retrospect_isSavedAndRestored_andEditable() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        WorldDao dao = AppDatabase.get(context).worldDao();
        WorldEntity world = new WorldEntity();
        world.title = "회고 저장 테스트";
        world.createdAt = System.currentTimeMillis();
        NodeEntity m1 = new NodeEntity();
        m1.title = "메인1";
        NodeEntity m2 = new NodeEntity();
        m2.title = "메인2";
        long worldId = dao.insertWorldWithMainNodes(world, m1, m2);
        long main1Id = dao.getNodes(worldId).get(0).id;
        long main2Id = dao.getNodes(worldId).get(1).id;
        assertTrue(dao.selectNode(main1Id, System.currentTimeMillis()));

        Intent open = new Intent(context, NodeSelectActivity.class);
        open.putExtra(NodeSelectActivity.EXTRA_WORLD_TITLE, world.title);
        open.putExtra(NodeSelectActivity.EXTRA_NODE_IDS, new long[] { main1Id, main2Id });
        open.putExtra(NodeSelectActivity.EXTRA_START_NODE_ID, main1Id);

        // 1) 회고 작성 → 저장
        try (ActivityScenario<NodeSelectActivity> scenario = ActivityScenario.launch(open)) {
            NodeSelectActivity select = waitForResumed(NodeSelectActivity.class);
            waitForCards(select);
            assertEquals("회고 작성하기", text(select.getWindow().getDecorView(), R.id.btn_primary));
            runOnMain(() -> select.findViewById(R.id.btn_primary).performClick());

            RetrospectActivity retro = waitForResumed(RetrospectActivity.class);
            assertNotNull(retro);
            runOnMain(() -> {
                retro.chips[0].performClick();                     // 안정
                retro.chips[RetrospectActivity.ETC_INDEX].performClick(); // 기타
                retro.etCustomValue.setText("건강");
                retro.findViewById(R.id.btn_add_value).performClick();
                retro.etGain.setText("얻은 것");
                retro.etHardship.setText("힘든 것");
                retro.etLoss.setText("잃은 것");
                retro.sbSatisfaction.setProgress(4);
                retro.findViewById(R.id.btn_done).performClick();
            });
            com.example.ifme.data.RetrospectEntity saved = waitForRetrospect(dao, main1Id, "얻은 것");
            assertEquals(Arrays.asList("안정", "건강"), saved.values);
            assertEquals("건강", saved.customValue);
            assertEquals("힘든 것", saved.hardship);
            assertEquals("잃은 것", saved.loss);
            assertEquals(4, saved.satisfaction);
            assertEquals(1, dao.countRetrospects(worldId));
        }

        long firstCreatedAt = dao.getRetrospect(main1Id).createdAt;

        // 2) 노드 선택 화면을 새로 열면 '회고 수정하기' + 전에 쓴 내용이 채워짐 → 수정 저장
        try (ActivityScenario<NodeSelectActivity> scenario = ActivityScenario.launch(open)) {
            NodeSelectActivity select = waitForResumed(NodeSelectActivity.class);
            waitForCards(select);
            assertEquals("회고 수정하기", text(select.getWindow().getDecorView(), R.id.btn_primary));
            runOnMain(() -> select.findViewById(R.id.btn_primary).performClick());

            RetrospectActivity retro = waitForResumed(RetrospectActivity.class);
            String[] state = new String[6];
            runOnMain(() -> {
                state[0] = retro.etGain.getText().toString();
                state[1] = String.valueOf(retro.chipSelected[0]);
                state[2] = String.valueOf(retro.chipSelected[RetrospectActivity.ETC_INDEX]);
                state[3] = retro.chips[RetrospectActivity.ETC_INDEX].getText().toString();
                state[4] = String.valueOf(retro.sbSatisfaction.getProgress());
                state[5] = String.valueOf(retro.chipSelected[1]);
            });
            assertEquals("얻은 것", state[0]);
            assertEquals("true", state[1]);
            assertEquals("true", state[2]);
            assertEquals("건강", state[3]);
            assertEquals("4", state[4]);
            assertEquals("false", state[5]);

            runOnMain(() -> {
                retro.etGain.setText("고친 얻은 것");
                retro.findViewById(R.id.btn_done).performClick();
            });
            com.example.ifme.data.RetrospectEntity edited = waitForRetrospect(dao, main1Id, "고친 얻은 것");
            assertEquals(Arrays.asList("안정", "건강"), edited.values);
            assertEquals(firstCreatedAt, edited.createdAt);
            assertTrue(edited.updatedAt >= edited.createdAt);
            assertEquals(1, dao.countRetrospects(worldId));
        }
    }

    /** 비교하기: 선택 노드의 예상/회고, 형제 노드의 예상이 DB에서 채워지고, '트리로 돌아가기'로 노드 선택 화면도 닫힘. */
    @Test
    public void compare_showsDbData_andBackToTreeClosesNodeSelect() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        WorldDao dao = AppDatabase.get(context).worldDao();
        WorldEntity world = new WorldEntity();
        world.title = "비교 테스트";
        world.createdAt = System.currentTimeMillis();
        NodeEntity m1 = new NodeEntity();
        m1.title = "취업";
        m1.expect = "돈 벌기\n경력 쌓기";
        m1.worry = "적성";
        m1.values = Arrays.asList("안정", "성장");
        m1.satisfaction = 8;
        NodeEntity m2 = new NodeEntity();
        m2.title = "대학원";
        m2.expect = "전문성";
        m2.worry = "수입 없음";
        m2.values = Arrays.asList("전문성", "성장");
        m2.satisfaction = 6;
        long worldId = dao.insertWorldWithMainNodes(world, m1, m2);
        long main1Id = dao.getNodes(worldId).get(0).id;
        long main2Id = dao.getNodes(worldId).get(1).id;
        assertTrue(dao.selectNode(main1Id, System.currentTimeMillis()));
        com.example.ifme.data.RetrospectEntity r = new com.example.ifme.data.RetrospectEntity();
        r.nodeId = main1Id;
        r.values = Arrays.asList("안정", "관계");
        r.gain = "월급";
        r.hardship = "야근";
        r.satisfaction = 5;
        dao.saveRetrospect(r, System.currentTimeMillis());

        Intent open = new Intent(context, NodeSelectActivity.class);
        open.putExtra(NodeSelectActivity.EXTRA_WORLD_TITLE, world.title);
        open.putExtra(NodeSelectActivity.EXTRA_NODE_IDS, new long[] { main1Id, main2Id });
        open.putExtra(NodeSelectActivity.EXTRA_START_NODE_ID, main1Id);

        // 마지막에 화면이 스스로 닫히므로 scenario.close() 를 부르지 않음
        ActivityScenario.launch(open);
        {
            NodeSelectActivity select = waitForResumed(NodeSelectActivity.class);
            waitForCards(select);
            boolean[] enabled = {false};
            runOnMain(() -> enabled[0] = select.findViewById(R.id.btn_compare).isEnabled());
            assertTrue("회고가 있으면 비교하기 버튼이 켜져야 함", enabled[0]);
            runOnMain(() -> select.findViewById(R.id.btn_compare).performClick());

            CompareActivity compare = waitForResumed(CompareActivity.class);
            assertNotNull(compare);
            android.view.View root = compare.getWindow().getDecorView();

            // 탭 0: 예상 vs 현실
            String left = waitForText(compare, R.id.compareCardLeft, "만족도 8/10");
            assertTrue(left, left.contains("취업") && left.contains("돈 벌기") && left.contains("경력 쌓기")
                    && left.contains("적성"));
            StringBuilder right = new StringBuilder();
            runOnMain(() -> collectTexts(compare.findViewById(R.id.compareCardRight), right));
            assertTrue(right.toString(), right.toString().contains("월급") && right.toString().contains("야근")
                    && right.toString().contains("만족도 5/10"));
            assertEquals("성장", text(root, R.id.compareVennLeftOnly));
            assertEquals("안정", text(root, R.id.compareVennBoth));
            assertEquals("관계", text(root, R.id.compareVennRightOnly));

            // 탭 1: 현실 vs 평행세계 (고르지 않은 '대학원'의 예상)
            runOnMain(() -> compare.findViewById(R.id.compareTabParallel).performClick());
            StringBuilder parallel = new StringBuilder();
            runOnMain(() -> collectTexts(compare.findViewById(R.id.compareCardRight), parallel));
            assertTrue(parallel.toString(), parallel.toString().contains("대학원")
                    && parallel.toString().contains("수입 없음") && parallel.toString().contains("만족도 6/10"));
            assertEquals("안정\n관계", text(root, R.id.compareVennLeftOnly));
            assertEquals("", text(root, R.id.compareVennBoth));
            assertEquals("전문성\n성장", text(root, R.id.compareVennRightOnly));

            // 트리로 돌아가기 → 비교 화면과 노드 선택 화면 모두 닫힘
            runOnMain(() -> compare.findViewById(R.id.compareBtnBackToTree).performClick());
            for (int i = 0; i < 50 && !select.isFinishing() && !select.isDestroyed(); i++) Thread.sleep(100);
            assertTrue("노드 선택 화면도 닫혀야 함", select.isFinishing() || select.isDestroyed());
        }
    }

    /** 결과 화면 요약 카드: 회고한 노드 수(그 세계 것만), 생성한 노드 수, 제목, 메인 노드가 DB 값으로 나옴. */
    @Test
    public void worldResult_showsRetrospectCountFromDb() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        WorldDao dao = AppDatabase.get(context).worldDao();
        long worldId = insertTestWorld(dao, "결과 테스트", "메인1", "메인2");
        long main1Id = dao.getNodes(worldId).get(0).id;
        NodeEntity child = new NodeEntity();
        child.worldId = worldId;
        child.parentNodeId = main1Id;
        child.isLeft = true;
        child.title = "하위";
        long childId = dao.insertNode(child);
        assertTrue(dao.selectNode(main1Id, 1000));
        assertTrue(dao.selectNode(childId, 2000));
        saveTestRetrospect(dao, main1Id);
        saveTestRetrospect(dao, childId);

        // 다른 세계의 회고는 세지 않아야 함
        long otherWorld = insertTestWorld(dao, "다른 세계", "A", "B");
        long otherMain = dao.getNodes(otherWorld).get(0).id;
        assertTrue(dao.selectNode(otherMain, 3000));
        saveTestRetrospect(dao, otherMain);

        Intent open = new Intent(context, WorldResultActivity.class);
        open.putExtra(WorldResultActivity.EXTRA_WORLD_ID, worldId);
        try (ActivityScenario<WorldResultActivity> scenario = ActivityScenario.launch(open)) {
            WorldResultActivity result = waitForResumed(WorldResultActivity.class);
            String retro = "";
            for (int i = 0; i < 50 && !retro.equals("2 개"); i++) {
                Thread.sleep(100);
                retro = text(result.getWindow().getDecorView(), R.id.tv_retro_count);
            }
            android.view.View root = result.getWindow().getDecorView();
            assertEquals("2 개", retro);
            assertEquals("3 개", text(root, R.id.tv_node_count));
            assertEquals("0 개월", text(root, R.id.tv_months));
            assertEquals("결과 테스트", text(root, R.id.tv_world_title));
            assertEquals("메인1 vs 메인2", text(root, R.id.tv_main_node));
        }
    }

    private static long insertTestWorld(WorldDao dao, String title, String c1, String c2) {
        WorldEntity world = new WorldEntity();
        world.title = title;
        world.choice1 = c1;
        world.choice2 = c2;
        world.createdAt = System.currentTimeMillis();
        NodeEntity n1 = new NodeEntity();
        n1.title = c1;
        NodeEntity n2 = new NodeEntity();
        n2.title = c2;
        return dao.insertWorldWithMainNodes(world, n1, n2);
    }

    private static void saveTestRetrospect(WorldDao dao, long nodeId) {
        com.example.ifme.data.RetrospectEntity r = new com.example.ifme.data.RetrospectEntity();
        r.nodeId = nodeId;
        r.gain = "회고 " + nodeId;
        dao.saveRetrospect(r, System.currentTimeMillis());
    }

    // 화면의 view(id) 안 글자에 expected 가 나타날 때까지 기다렸다가 전체 글자를 돌려줌
    private static String waitForText(android.app.Activity a, int id, String expected) throws Exception {
        String[] t = {""};
        for (int i = 0; i < 50; i++) {
            Thread.sleep(100);
            runOnMain(() -> {
                StringBuilder sb = new StringBuilder();
                collectTexts(a.findViewById(id), sb);
                t[0] = sb.toString();
            });
            if (t[0].contains(expected)) return t[0];
        }
        throw new AssertionError("'" + expected + "' 가 보이지 않음: " + t[0]);
    }

    // 회고의 gain 이 expectedGain 으로 저장될 때까지 대기
    private static com.example.ifme.data.RetrospectEntity waitForRetrospect(
            WorldDao dao, long nodeId, String expectedGain) throws Exception {
        com.example.ifme.data.RetrospectEntity r = null;
        for (int i = 0; i < 50; i++) {
            Thread.sleep(100);
            r = dao.getRetrospect(nodeId);
            if (r != null && expectedGain.equals(r.gain)) return r;
        }
        throw new AssertionError("회고가 DB에 저장되지 않음: " + (r == null ? "null" : r.gain));
    }

    private static int countPlus(TreeActivity tree) {
        int[] n = {0};
        runOnMain(() -> {
            android.view.ViewGroup c = tree.findViewById(R.id.treeContainer);
            for (int i = 0; i < c.getChildCount(); i++) {
                android.view.View v = c.getChildAt(i);
                if (v instanceof android.widget.TextView
                        && "+".contentEquals(((android.widget.TextView) v).getText())) n[0]++;
            }
        });
        return n[0];
    }

    // 노드 선택 화면이 DB에서 카드를 다 불러올 때까지 대기
    private static void waitForCards(NodeSelectActivity select) throws Exception {
        for (int i = 0; i < 50; i++) {
            Thread.sleep(100);
            boolean[] ready = {false};
            runOnMain(() -> {
                androidx.viewpager2.widget.ViewPager2 vp = select.findViewById(R.id.vp_node_cards);
                if (vp.getAdapter() == null) return;
                androidx.recyclerview.widget.RecyclerView rv =
                        (androidx.recyclerview.widget.RecyclerView) vp.getChildAt(0);
                ready[0] = rv.findViewHolderForAdapterPosition(vp.getCurrentItem()) != null;
            });
            if (ready[0]) return;
        }
        throw new AssertionError("노드 카드를 불러오지 못함");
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
        // 트리를 다시 그리는 중이면 위치가 아직 0 이라 엉뚱한 '+' 를 고를 수 있으므로, 배치가 끝난 뒤에만 찾음
        if (card == null || card.getWidth() == 0 || container.isLayoutRequested()) return null;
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
