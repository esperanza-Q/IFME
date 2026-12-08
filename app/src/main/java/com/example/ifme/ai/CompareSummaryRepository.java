package com.example.ifme.ai;

import android.content.Context;
import android.util.Log;

import com.example.ifme.data.AiCacheDao;
import com.example.ifme.data.AppDatabase;
import com.example.ifme.data.NodeEntity;
import com.example.ifme.data.RetrospectEntity;
import com.example.ifme.data.WorldDao;
import com.example.ifme.data.WorldEntity;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class CompareSummaryRepository {

    public static final String API_NAME = "compare-summary";
    private static final String TAG = "CompareSummary";

    private static final int CONNECT_TIMEOUT_SEC = 10;
    private static final int READ_TIMEOUT_SEC = 30;
    private static final long WAIT_POLL_MS = 300;
    private static final long WAIT_MAX_MS = 70_000;

    private static volatile CompareSummaryApi api;

    private static final Map<Long, Integer> running = new HashMap<>();

    private CompareSummaryRepository() {
    }

    private static CompareSummaryApi api() {
        if (api == null) {
            synchronized (CompareSummaryRepository.class) {
                if (api == null) {
                    api = AiHttp.createService(CompareSummaryApi.class,
                            CONNECT_TIMEOUT_SEC, READ_TIMEOUT_SEC);
                }
            }
        }
        return api;
    }

    public static void regenerateInBackground(Context context, long chosenId) {
        Context app = context.getApplicationContext();
        markRunning(chosenId, true);
        AiHttp.NETWORK.execute(() -> {
            try {
                generate(app, chosenId, true);
            } catch (Exception e) {
                Log.w(TAG, "AI 요약 생성 중 오류", e);
            } finally {
                markRunning(chosenId, false);
            }
        });
    }

    public static AiResult<CompareSummaryDto.Response> loadForCompare(Context context, long chosenId) {
        Context app = context.getApplicationContext();
        waitWhileRunning(chosenId);

        AppDatabase db = AppDatabase.get(app);
        Prepared p = prepare(db.worldDao(), chosenId);
        if (p == null) return null;

        CompareSummaryDto.Response stored = AiCache.get(db.aiCacheDao(), API_NAME,
                p.worldId, chosenId, p.hash, CompareSummaryDto.Response.class);
        if (stored != null) {
            Log.i(TAG, "저장된 AI 요약 사용 (node=" + chosenId + ")");
            return AiResult.success(stored);
        }
        Log.i(TAG, "저장된 AI 요약이 없어 한 번 생성 (node=" + chosenId + ")");
        return generate(app, chosenId, false);
    }

    static AiResult<CompareSummaryDto.Response> generate(Context app, long chosenId, boolean deleteOld) {
        AppDatabase db = AppDatabase.get(app);
        WorldDao dao = db.worldDao();
        AiCacheDao cacheDao = db.aiCacheDao();

        NodeEntity chosen = dao.getNode(chosenId);
        if (chosen == null) return null;
        if (deleteOld) AiCache.delete(cacheDao, API_NAME, chosen.worldId, chosenId);

        Prepared p = prepare(dao, chosenId);
        if (p == null) return null;

        markRunning(chosenId, true);
        try {
            AiResult<CompareSummaryDto.Response> result =
                    AiCallExecutor.execute(api().compareSummary(AiHttp.jsonBody(p.body)));
            if (!result.isSuccess()) {
                Log.w(TAG, "AI 요약 실패, 비교 화면은 DB 문장으로 표시: " + result);
                return result;
            }
            Prepared now = prepare(dao, chosenId);
            if (now != null && now.hash.equals(p.hash)) {
                AiCache.put(cacheDao, API_NAME, p.worldId, chosenId, p.hash, result.body);
                Log.i(TAG, "AI 요약 생성 후 저장 (node=" + chosenId + ", request_id="
                        + result.body.requestId + ", model=" + result.body.model + ")");
            } else {
                Log.i(TAG, "응답 대기 중 회고가 바뀌어 저장하지 않음 (node=" + chosenId + ")");
            }
            return result;
        } finally {
            markRunning(chosenId, false);
        }
    }

    static Prepared prepare(WorldDao dao, long chosenId) {
        NodeEntity chosen = dao.getNode(chosenId);
        RetrospectEntity retro = chosen == null ? null : dao.getRetrospect(chosenId);
        if (chosen == null || retro == null || retro.isDraft) return null;
        WorldEntity world = dao.getWorld(chosen.worldId);
        if (world == null) return null;

        NodeEntity other = null;
        for (NodeEntity n : dao.getNodes(chosen.worldId)) {
            if (n.id != chosen.id && Objects.equals(n.parentNodeId, chosen.parentNodeId)) {
                other = n;
                break;
            }
        }

        CompareSummaryDto.Request request = new CompareSummaryDto.Request();
        request.world = AiInput.World.from(world);
        request.chosen = AiInput.Node.from(chosen, AiInput.depthOf(dao, chosen), retro);
        request.other = other == null ? null : AiInput.Node.from(other, AiInput.depthOf(dao, other), null);

        Prepared p = new Prepared();
        p.worldId = world.id;
        p.body = AiHttp.GSON.toJson(request);
        p.hash = AiCache.sha256(hashSource(request));
        return p;
    }

    static String hashSource(CompareSummaryDto.Request request) {
        JsonObject tree = AiHttp.GSON.toJsonTree(request).getAsJsonObject();
        JsonObject worldJson = tree.getAsJsonObject("world");
        if (worldJson != null) worldJson.remove("finished");
        return AiHttp.GSON.toJson(tree);
    }

    private static void markRunning(long nodeId, boolean start) {
        synchronized (running) {
            Integer count = running.get(nodeId);
            int next = (count == null ? 0 : count) + (start ? 1 : -1);
            if (next <= 0) running.remove(nodeId);
            else running.put(nodeId, next);
        }
    }

    private static boolean isRunning(long nodeId) {
        synchronized (running) {
            return running.containsKey(nodeId);
        }
    }

    private static void waitWhileRunning(long nodeId) {
        long waited = 0;
        while (isRunning(nodeId) && waited < WAIT_MAX_MS) {
            try {
                Thread.sleep(WAIT_POLL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            waited += WAIT_POLL_MS;
        }
    }

    static class Prepared {
        long worldId;
        String body;
        String hash;
    }
}
