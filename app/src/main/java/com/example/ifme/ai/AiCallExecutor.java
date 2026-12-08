package com.example.ifme.ai;

import com.google.gson.annotations.SerializedName;

import java.io.IOException;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

public final class AiCallExecutor {

    static final long RETRY_DELAY_MS = 1000;

    private AiCallExecutor() {
    }

    public static <T> AiResult<T> execute(Call<T> call) {
        Call<T> current = call;
        for (int attempt = 0; ; attempt++) {
            AiResult<T> result = executeOnce(current);
            if (attempt == 0 && isRetryable(result)) {
                try {
                    Thread.sleep(RETRY_DELAY_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return result;
                }
                current = current.clone();
                continue;
            }
            return result;
        }
    }

    static boolean isRetryable(AiResult<?> result) {
        return result.kind == AiResult.Kind.HTTP_ERROR
                && (result.httpCode == 502 || result.httpCode == 504);
    }

    private static <T> AiResult<T> executeOnce(Call<T> call) {
        try {
            Response<T> response = call.execute();
            if (response.isSuccessful() && response.body() != null) {
                return AiResult.success(response.body());
            }
            ErrorResponse error = parseError(response.errorBody());
            return AiResult.httpError(response.code(),
                    error != null && error.error != null ? error.error.code : null,
                    error != null && error.error != null ? error.error.message : null,
                    error != null ? error.requestId : null);
        } catch (IOException e) {
            return AiResult.networkError(e.getClass().getSimpleName() + ": " + e.getMessage());
        } catch (RuntimeException e) {
            return AiResult.networkError(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private static ErrorResponse parseError(ResponseBody body) {
        if (body == null) return null;
        try {
            return AiHttp.GSON.fromJson(body.string(), ErrorResponse.class);
        } catch (Exception e) {
            return null;
        }
    }

    static class ErrorResponse {
        @SerializedName("request_id")
        String requestId;
        ErrorDetail error;
    }

    static class ErrorDetail {
        String code;
        String message;
    }
}
