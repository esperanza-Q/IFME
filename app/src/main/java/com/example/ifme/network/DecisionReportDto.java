package com.example.ifme.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class DecisionReportDto {

    // --- Request ---
    public static class DecisionReportRequest {
        public int year;
        public int month;
        public String locale = "ko-KR";
        public List<ReportWorldInput> worlds;

        public DecisionReportRequest(int year, int month, List<ReportWorldInput> worlds) {
            this.year = year;
            this.month = month;
            this.worlds = worlds;
        }
    }

    public static class ReportWorldInput {
        public WorldInput world;
        public List<NodeInput> nodes;
        @SerializedName("chosen_satisfaction")
        public Integer chosenSatisfaction;
        @SerializedName("parallel_satisfaction")
        public Integer parallelSatisfaction;

        public ReportWorldInput(WorldInput world, List<NodeInput> nodes,
                                Integer chosenSatisfaction, Integer parallelSatisfaction) {
            this.world = world;
            this.nodes = nodes;
            this.chosenSatisfaction = chosenSatisfaction;
            this.parallelSatisfaction = parallelSatisfaction;
        }
    }

    public static class WorldInput {
        @SerializedName("world_id")
        public long worldId;
        public String title;
        public String choice1;
        public String choice2;
        @SerializedName("period_value")
        public int periodValue;
        @SerializedName("period_unit")
        public String periodUnit;
        @SerializedName("created_at")
        public long createdAt;
        public boolean finished;
    }

    public static class NodeInput {
        @SerializedName("node_id")
        public long nodeId;
        @SerializedName("parent_node_id")
        public Long parentNodeId;
        public int depth;
        public String title;
        public List<String> values;
        public String expect;
        public String worry;
        public int satisfaction;
        public boolean selected;
        @SerializedName("selected_at")
        public Long selectedAt;
        public RetrospectInput retrospect;
    }

    public static class RetrospectInput {
        public List<String> values;
        public String gain;
        public String hardship;
        public int satisfaction;
        @SerializedName("updated_at")
        public long updatedAt;
    }

    // --- Response ---
    public static class DecisionReportResponse {
        @SerializedName("request_id")
        public String requestId;
        public TypeBlock type;
        public SatisfactionBlock satisfaction;
        @SerializedName("top_values")
        public List<TopValueItem> topValues;
        @SerializedName("worry_hit")
        public WorryHitBlock worryHit;
        @SerializedName("choose_again")
        public ChooseAgainBlock chooseAgain;
        @SerializedName("one_liner")
        public String oneLiner;
        public String model;
        @SerializedName("generated_at")
        public long generatedAt;
    }

    public static class TypeBlock {
        public String title;
        public String description;
        public List<String> keywords;
    }

    public static class SatisfactionBlock {
        @SerializedName("expected_avg")
        public float expectedAvg;
        @SerializedName("actual_avg")
        public float actualAvg;
        public float gap;
        public String comment;
    }

    public static class TopValueItem {
        public String name;
        public int count;
    }

    public static class WorryHitBlock {
        public int total;
        public int happened;
    }

    public static class ChooseAgainBlock {
        public int total;
        public int same;
    }
}