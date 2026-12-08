package com.example.ifme.ai;

public final class AiResult<T> {

    public enum Kind { SUCCESS, HTTP_ERROR, NETWORK_ERROR }

    public final Kind kind;
    public final T body;
    public final int httpCode;
    public final String errorCode;
    public final String errorMessage;
    public final String requestId;

    private AiResult(Kind kind, T body, int httpCode, String errorCode,
                     String errorMessage, String requestId) {
        this.kind = kind;
        this.body = body;
        this.httpCode = httpCode;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.requestId = requestId;
    }

    public static <T> AiResult<T> success(T body) {
        return new AiResult<>(Kind.SUCCESS, body, 200, null, null, null);
    }

    public static <T> AiResult<T> httpError(int httpCode, String errorCode,
                                            String errorMessage, String requestId) {
        return new AiResult<>(Kind.HTTP_ERROR, null, httpCode, errorCode, errorMessage, requestId);
    }

    public static <T> AiResult<T> networkError(String message) {
        return new AiResult<>(Kind.NETWORK_ERROR, null, 0, null, message, null);
    }

    public boolean isSuccess() {
        return kind == Kind.SUCCESS && body != null;
    }

    @Override
    public String toString() {
        if (kind == Kind.SUCCESS) return "SUCCESS";
        if (kind == Kind.NETWORK_ERROR) return "NETWORK_ERROR: " + errorMessage;
        return "HTTP " + httpCode + " " + errorCode + " (request_id=" + requestId + "): " + errorMessage;
    }
}
