package com.example.ifme;

import android.util.Log;

import com.example.ifme.data.NodeEntity;
import com.example.ifme.data.RetrospectEntity;
import com.example.ifme.data.WorldDao;
import com.example.ifme.data.WorldEntity;
import com.example.ifme.data.WorldSummaryEntity;
import com.example.ifme.network.DecisionReportDto;
import com.example.ifme.network.RetrofitClient;
import com.example.ifme.network.WorldSummaryDto;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Response;

public final class SummaryCardGenerator {

    static final String EMPTY = "작성한 내용이 없어요";

    private SummaryCardGenerator() {
    }

    public static WorldSummaryEntity generateAndSave(WorldDao dao, long worldId) {
        WorldEntity world = dao.getWorld(worldId);
        if (world == null) return null;

        NodeEntity chosen = null, other = null;
        for (NodeEntity n : dao.getNodes(worldId)) {
            if (n.parentNodeId != null) continue;
            if (n.selectedAt != null && chosen == null) chosen = n;
            else other = n;
        }
        if (chosen == null) {
            chosen = other;
            other = null;
        }
        RetrospectEntity retro = chosen == null ? null : dao.getRetrospect(chosen.id);

        WorldSummaryEntity s = new WorldSummaryEntity();
        s.worldId = worldId;
        s.worldTitle = world.title;
        s.createdAt = System.currentTimeMillis();

        s.chosenTitle = chosen != null ? chosen.title : world.choice1;
        s.otherTitle = other != null ? other.title : world.choice2;

        s.expectScore = chosen != null ? chosen.satisfaction : 0;
        s.realScore = retro != null ? retro.satisfaction : 0;
        s.expectBody = "기대: " + orEmpty(chosen == null ? null : chosen.expect)
                + "\n실제: " + orEmpty(retro == null ? null : retro.gain);
        s.worryBody = "걱정: " + orEmpty(chosen == null ? null : chosen.worry)
                + "\n실제: " + orEmpty(retro == null ? null : retro.hardship);

        List<String> chosenValues = retro != null && hasAny(retro.values) ? retro.values
                : chosen != null ? chosen.values : new ArrayList<>();
        s.oneLine = oneLine(s.chosenTitle, s.expectScore, s.realScore,
                retro != null, firstNonBlank(chosenValues));

        s.otherScore = other != null ? other.satisfaction : 0;
        s.chosenBullets = bullets(retro == null ? null : retro.gain, retro == null ? null : retro.hardship);
        s.otherBullets = bullets(other == null ? null : other.expect, other == null ? null : other.worry);
        s.chosenTags = tags(chosenValues);
        s.otherTags = tags(other != null ? other.values : null);

        dao.upsertWorldSummary(s);
        return s;
    }

    static String oneLine(String title, int expect, int real, boolean hasRetro, String topValue) {
        String subject = "'" + title + "'" + josa(title, "은", "는");
        String sentence;
        if (!hasRetro) {
            sentence = " 아직 회고가 없어 결과를 비교할 수 없어요.";
        } else if (real - expect >= 2) {
            sentence = " 기대보다 더 큰 만족을 준 선택이었어요.";
        } else if (expect - real >= 2) {
            sentence = " 기대에는 못 미쳤지만, 직접 부딪히며 많이 배운 선택이었어요.";
        } else {
            sentence = " 예상했던 만큼의 만족을 준 선택이었어요.";
        }
        String result = subject + sentence;
        if (topValue != null) {
            result += " 가장 중요했던 가치는 '" + topValue + "'" + josa(topValue, "이었어요.", "였어요.");
        }
        return result;
    }

    static String bullets(String first, String second) {
        StringBuilder sb = new StringBuilder();
        for (String line : new String[]{first, second}) {
            if (line == null || line.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append("• ").append(line.trim());
        }
        return sb.length() == 0 ? "• " + EMPTY : sb.toString();
    }

    static List<String> tags(List<String> values) {
        List<String> tags = new ArrayList<>();
        if (values == null) return tags;
        for (String v : values) {
            if (v == null || v.trim().isEmpty()) continue;
            tags.add("#" + v.trim().replaceAll("\\s+", ""));
            if (tags.size() == 3) break;
        }
        return tags;
    }

    private static String orEmpty(String text) {
        return text == null || text.trim().isEmpty() ? EMPTY : text.trim();
    }

    private static boolean hasAny(List<String> values) {
        return firstNonBlank(values) != null;
    }

    private static String firstNonBlank(List<String> values) {
        if (values == null) return null;
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) return v.trim();
        }
        return null;
    }

    private static String bulletsOf(List<String> list) {
        if (list == null) return bullets(null, null);
        return bullets(list.size() > 0 ? list.get(0) : null, list.size() > 1 ? list.get(1) : null);
    }

    static String josa(String word, String withBatchim, String withoutBatchim) {
        if (word == null || word.isEmpty()) return withoutBatchim;
        char last = word.charAt(word.length() - 1);
        if (last < 0xAC00 || last > 0xD7A3) return withoutBatchim;
        return (last - 0xAC00) % 28 != 0 ? withBatchim : withoutBatchim;
    }

    static boolean applyAiSummary(WorldDao dao, WorldSummaryEntity s, long worldId) {
        try {
            WorldSummaryDto.WorldSummaryRequest request = buildAiRequest(dao, worldId);
            if (request == null) return false;

            Response<WorldSummaryDto.WorldSummaryResponse> res =
                    RetrofitClient.getApi().createWorldSummary(request).execute();
            if (!res.isSuccessful() || res.body() == null) {
                Log.e("SummaryCard", "API error " + res.code());
                return false;
            }

            WorldSummaryDto.WorldSummaryResponse body = res.body();
            s.expectBody = body.expectSummary;
            s.worryBody = body.worrySummary;
            s.oneLine = body.aiSummary;
            if (body.parallelCard != null) {
                s.chosenBullets = bulletsOf(body.parallelCard.chosenPath.bullets);
                s.otherBullets = bulletsOf(body.parallelCard.otherPath.bullets);
                s.chosenTags = tags(body.parallelCard.chosenPath.tags);
                s.otherTags = tags(body.parallelCard.otherPath.tags);
            }
            dao.upsertWorldSummary(s);
            return true;
        } catch (Exception e) {
            Log.e("SummaryCard", "AI summary failed", e);
            return false;
        }
    }

    private static WorldSummaryDto.WorldSummaryRequest buildAiRequest(WorldDao dao, long worldId) {
        WorldEntity w = dao.getWorld(worldId);
        if (w == null) return null;

        NodeEntity chosen = null, other = null;
        for (NodeEntity n : dao.getNodes(worldId)) {
            if (n.parentNodeId != null) continue;
            if (n.selectedAt != null && chosen == null) chosen = n;
            else other = n;
        }
        if (chosen == null) return null;
        RetrospectEntity retro = dao.getRetrospect(chosen.id);
        if (retro == null) return null;

        DecisionReportDto.WorldInput wi = new DecisionReportDto.WorldInput();
        wi.worldId = w.id;
        wi.title = w.title;
        wi.choice1 = w.choice1;
        wi.choice2 = w.choice2;
        wi.periodValue = Math.max(1, w.periodValue);
        wi.periodUnit = w.periodUnit;      // ReportActivity처럼 "일","주","개월","년" 검사 필요
        wi.createdAt = w.createdAt;
        wi.finished = w.finished;

        return new WorldSummaryDto.WorldSummaryRequest(
                wi, toNodeInput(chosen, retro), other == null ? null : toNodeInput(other, null));
    }

    private static DecisionReportDto.NodeInput toNodeInput(NodeEntity n, RetrospectEntity r) {
        DecisionReportDto.NodeInput ni = new DecisionReportDto.NodeInput();
        ni.nodeId = n.id;
        ni.parentNodeId = n.parentNodeId;
        ni.depth = 1;
        ni.title = n.title;
        ni.values = n.values != null ? n.values : new ArrayList<>();
        ni.expect = n.expect;
        ni.worry = n.worry;
        ni.satisfaction = Math.max(0, Math.min(10, n.satisfaction));
        ni.selected = n.selectedAt != null;
        ni.selectedAt = n.selectedAt;
        if (r != null) {
            DecisionReportDto.RetrospectInput ri = new DecisionReportDto.RetrospectInput();
            ri.values = r.values != null ? new ArrayList<>(r.values) : new ArrayList<>();
            if (r.customValue != null && !r.customValue.trim().isEmpty()
                    && !ri.values.contains(r.customValue.trim())) ri.values.add(r.customValue.trim());
            ri.gain = r.gain;
            ri.hardship = r.hardship;
            ri.satisfaction = Math.max(0, Math.min(10, r.satisfaction));
            ri.updatedAt = r.updatedAt;
            ni.retrospect = ri;
        }
        return ni;
    }
}
