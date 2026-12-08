package com.example.ifme.network;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class WorldSummaryDto {

    public static class WorldSummaryRequest {
        public DecisionReportDto.WorldInput world;
        public DecisionReportDto.NodeInput chosen;
        public DecisionReportDto.NodeInput other;   // 없으면 null
        public String locale = "ko-KR";

        public WorldSummaryRequest(DecisionReportDto.WorldInput world,
                                   DecisionReportDto.NodeInput chosen,
                                   DecisionReportDto.NodeInput other) {
            this.world = world;
            this.chosen = chosen;
            this.other = other;
        }
    }

    public static class WorldSummaryResponse {
        @SerializedName("request_id") public String requestId;
        @SerializedName("expect_summary") public String expectSummary;
        @SerializedName("worry_summary") public String worrySummary;
        @SerializedName("ai_summary") public String aiSummary;
        @SerializedName("parallel_card") public ParallelCard parallelCard;   // null이면 other 없음
        public String model;
        @SerializedName("generated_at") public long generatedAt;
    }

    public static class ParallelCard {
        @SerializedName("chosen_path") public PathBlock chosenPath;
        @SerializedName("other_path") public PathBlock otherPath;
    }

    public static class PathBlock {
        public List<String> bullets;   // [작은 문장, 큰 문장]
        public List<String> tags;      // # 없음
    }
}