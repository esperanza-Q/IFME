package com.example.ifme.data;

import androidx.room.TypeConverter;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/** List<String> 를 DB 에 JSON 문자열로 저장하기 위한 변환기. */
public class Converters {

    @TypeConverter
    public static String fromList(List<String> list) {
        JSONArray array = new JSONArray();
        if (list != null) {
            for (String item : list) array.put(item);
        }
        return array.toString();
    }

    @TypeConverter
    public static List<String> toList(String json) {
        List<String> list = new ArrayList<>();
        if (json == null || json.isEmpty()) return list;
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) list.add(array.getString(i));
        } catch (JSONException ignored) {
            // 잘못된 값이면 빈 목록으로 처리
        }
        return list;
    }
}
