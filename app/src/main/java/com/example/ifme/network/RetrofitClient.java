package com.example.ifme.network;

import com.example.ifme.BuildConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    private static volatile IfmeAiApi instance;

    public static IfmeAiApi getApi() {
        if (instance == null) {
            synchronized (RetrofitClient.class) {
                if (instance == null) {
                    OkHttpClient client = new OkHttpClient.Builder()
                            .connectTimeout(15, TimeUnit.SECONDS)
                            .readTimeout(45, TimeUnit.SECONDS)
                            .writeTimeout(15, TimeUnit.SECONDS)
                            .addInterceptor(chain -> {
                                Request request = chain.request().newBuilder()
                                        .addHeader("Authorization", "Bearer " + BuildConfig.AI_API_KEY)
                                        .build();
                                return chain.proceed(request);
                            })
                            .build();

                    Gson gson = new GsonBuilder()
                            .serializeNulls()
                            .create();

                    Retrofit retrofit = new Retrofit.Builder()
                            .baseUrl(BuildConfig.AI_BASE_URL)
                            .client(client)
                            .addConverterFactory(GsonConverterFactory.create(gson))
                            .build();

                    instance = retrofit.create(IfmeAiApi.class);
                }
            }
        }
        return instance;
    }
}