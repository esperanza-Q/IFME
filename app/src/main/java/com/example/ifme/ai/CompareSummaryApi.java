package com.example.ifme.ai;

import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface CompareSummaryApi {

    @POST("v1/ai/compare-summary")
    Call<CompareSummaryDto.Response> compareSummary(@Body RequestBody body);
}
