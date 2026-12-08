package com.example.ifme.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface AiCacheDao {

    @Query("SELECT * FROM ai_cache WHERE api = :api AND worldId = :worldId AND targetId = :targetId")
    AiCacheEntity get(String api, long worldId, long targetId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void put(AiCacheEntity entry);

    @Query("DELETE FROM ai_cache WHERE api = :api AND worldId = :worldId AND targetId = :targetId")
    void delete(String api, long worldId, long targetId);
}
