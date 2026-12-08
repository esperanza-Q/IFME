package com.example.ifme.ai;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public final class CompareSummaryDto {

    private CompareSummaryDto() {
    }

    public static class Request {
        public AiInput.World world;
        public AiInput.Node chosen;
        public AiInput.Node other;
        public String locale = "ko-KR";
    }

    public static class Response {
        @SerializedName("request_id")
        public String requestId;
        @SerializedName("expect_vs_real")
        public ExpectVsReal expectVsReal;
        public RealVsParallel parallel;
        public String model;
        @SerializedName("generated_at")
        public long generatedAt;
    }

    public static class ExpectVsReal {
        public Card expect;
        public Card real;
    }

    public static class RealVsParallel {
        public Card real;
        public Card parallel;
    }

    public static class Card {
        public List<String> good;
        public List<String> bad;

        public List<String> goodOrEmpty() {
            return good == null ? new ArrayList<>() : good;
        }

        public List<String> badOrEmpty() {
            return bad == null ? new ArrayList<>() : bad;
        }
    }
}
