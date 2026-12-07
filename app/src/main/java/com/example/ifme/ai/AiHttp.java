package com.example.ifme.ai;

import com.example.ifme.BuildConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class AiHttp {

    public static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    public static final Gson GSON = new GsonBuilder().serializeNulls().create();

    public static final ExecutorService NETWORK = Executors.newCachedThreadPool();

    private static final OkHttpClient BASE_CLIENT = new OkHttpClient.Builder()
            .addInterceptor(chain -> {
                Request request = chain.request().newBuilder()
                        .header("Authorization", "Bearer " + BuildConfig.AI_API_KEY)
                        .header("X-Request-Id", UUID.randomUUID().toString())
                        .build();
                return chain.proceed(request);
            })
            .build();

    private AiHttp() {
    }

    public static <S> S createService(Class<S> service, int connectTimeoutSec, int readTimeoutSec) {
        OkHttpClient client = BASE_CLIENT.newBuilder()
                .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
                .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
                .writeTimeout(connectTimeoutSec, TimeUnit.SECONDS)
                .build();
        String baseUrl = BuildConfig.AI_BASE_URL.endsWith("/")
                ? BuildConfig.AI_BASE_URL : BuildConfig.AI_BASE_URL + "/";
        return new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create(GSON))
                .build()
                .create(service);
    }

    public static RequestBody jsonBody(String json) {
        return RequestBody.create(json, JSON);
    }
}
