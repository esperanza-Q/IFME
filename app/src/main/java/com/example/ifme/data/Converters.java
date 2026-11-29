package com.example.ifme.data;

import androidx.room.TypeConverter;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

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
        }
        return list;
    }
}
