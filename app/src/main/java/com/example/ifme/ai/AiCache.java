package com.example.ifme.ai;

import com.example.ifme.data.AiCacheDao;
import com.example.ifme.data.AiCacheEntity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class AiCache {

    private AiCache() {
    }

    public static <T> T get(AiCacheDao dao, String api, long worldId, long targetId,
                            String inputHash, Class<T> type) {
        AiCacheEntity entry = dao.get(api, worldId, targetId);
        if (entry == null || !entry.inputHash.equals(inputHash)) return null;
        try {
            return AiHttp.GSON.fromJson(entry.responseJson, type);
        } catch (Exception e) {
            return null;
        }
    }

    public static void put(AiCacheDao dao, String api, long worldId, long targetId,
                           String inputHash, Object response) {
        AiCacheEntity entry = new AiCacheEntity();
        entry.api = api;
        entry.worldId = worldId;
        entry.targetId = targetId;
        entry.inputHash = inputHash;
        entry.responseJson = AiHttp.GSON.toJson(response);
        entry.createdAt = System.currentTimeMillis();
        dao.put(entry);
    }

    public static void delete(AiCacheDao dao, String api, long worldId, long targetId) {
        dao.delete(api, worldId, targetId);
    }

    public static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
