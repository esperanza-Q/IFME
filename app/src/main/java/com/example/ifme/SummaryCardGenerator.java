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

    static final String MSG_NO_RETRO = "회고를 작성하면 AI 요약을 볼 수 있어요.";

    // 제목과 점수만 채우고 문장은 비워 둠. DB에는 저장하지 않음
    public static WorldSummaryEntity createBase(WorldDao dao, long worldId) {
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
        s.otherScore = other != null ? other.satisfaction : 0;
        return s;
    }

    static void fillLoading(WorldSummaryEntity s) {
        s.expectBody = "기대와 실제를 비교하는 중...";
        s.worryBody = "걱정과 실제 어려움을 정리하는 중...";
        s.oneLine = "한 줄 요약을 만드는 중...";
        s.chosenBullets = "• 선택한 길을 정리하는 중...";
        s.otherBullets = "• 선택하지 않은 길을 정리하는 중...";
    }

    static void fillError(WorldSummaryEntity s, String message) {
        s.expectBody = "아직 보여 줄 요약이 없어요.";
        s.worryBody = "아직 보여 줄 요약이 없어요.";
        s.oneLine = message;
        s.chosenBullets = "• 아직 보여 줄 내용이 없어요.";
        s.otherBullets = "• 아직 보여 줄 내용이 없어요.";
    }

    // 성공하면 null, 실패하면 화면에 보여 줄 문구를 돌려줌. 성공했을 때만 DB에 저장
    static String applyAiSummary(WorldDao dao, WorldSummaryEntity s, long worldId) {
        try {
            WorldSummaryDto.WorldSummaryRequest request = buildAiRequest(dao, worldId);
            if (request == null) return MSG_NO_RETRO;

            Response<WorldSummaryDto.WorldSummaryResponse> res =
                    RetrofitClient.getApi().createWorldSummary(request).execute();
            if (!res.isSuccessful() || res.body() == null) {
                Log.e("SummaryCard", "API error " + res.code());
                return messageForCode(res.code());
            }

            WorldSummaryDto.WorldSummaryResponse body = res.body();
            if (body.expectSummary == null || body.worrySummary == null || body.aiSummary == null) {
                return "AI 응답 형식이 올바르지 않아요.";
            }
            s.expectBody = body.expectSummary;
            s.worryBody = body.worrySummary;
            s.oneLine = body.aiSummary;

            if (body.parallelCard != null
                    && body.parallelCard.chosenPath != null && body.parallelCard.otherPath != null) {
                s.chosenBullets = bulletsOf(body.parallelCard.chosenPath.bullets);
                s.otherBullets = bulletsOf(body.parallelCard.otherPath.bullets);
                s.chosenTags = tags(body.parallelCard.chosenPath.tags);
                s.otherTags = tags(body.parallelCard.otherPath.tags);
            } else {
                s.chosenBullets = "• 비교할 다른 선택지가 없어요.";
                s.otherBullets = "• 비교할 다른 선택지가 없어요.";
            }
            dao.upsertWorldSummary(s);
            return null;
        } catch (java.net.SocketTimeoutException e) {
            Log.e("SummaryCard", "timeout", e);
            return "AI 응답이 너무 늦어요. 잠시 후 다시 시도해 주세요.";
        } catch (java.net.UnknownHostException | java.net.ConnectException e) {
            Log.e("SummaryCard", "connect failed", e);
            return "서버에 연결할 수 없어요. 네트워크와 서버 주소를 확인해 주세요.";
        } catch (Exception e) {
            Log.e("SummaryCard", "AI summary failed", e);
            return "요약을 불러오는 중 문제가 생겼어요.";
        }
    }

    private static String messageForCode(int code) {
        switch (code) {
            case 401: return "서버 인증에 실패했어요. 앱의 AI_API_KEY 설정을 확인해 주세요.";
            case 404: return "서버에서 요약 기능을 찾을 수 없어요. 서버 버전을 확인해 주세요.";
            case 422: return "요약에 필요한 기록 형식이 올바르지 않아요.";
            case 429: return "요청이 많아요. 잠시 후 다시 시도해 주세요.";
            case 502: return "AI가 지금 바빠요. 잠시 후 다시 시도해 주세요.";
            case 504: return "AI 응답이 늦어지고 있어요. 잠시 후 다시 시도해 주세요.";
            default: return "서버 오류가 발생했어요. (" + code + ")";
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
