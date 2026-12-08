package com.example.ifme.network;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface IfmeAiApi {
    @POST("/v1/ai/decision-report")
    Call<DecisionReportDto.DecisionReportResponse> createDecisionReport(
            @Body DecisionReportDto.DecisionReportRequest request
    );

    @POST("/v1/ai/world-summary")
    Call<WorldSummaryDto.WorldSummaryResponse> createWorldSummary(
            @Body WorldSummaryDto.WorldSummaryRequest request
    );
}