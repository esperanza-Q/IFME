package com.example.ifme.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(
        tableName = "ai_cache",
        primaryKeys = {"api", "worldId", "targetId"},
        foreignKeys = @ForeignKey(
                entity = WorldEntity.class,
                parentColumns = "id",
                childColumns = "worldId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("worldId")}
)
public class AiCacheEntity {

    @NonNull
    public String api = "";

    public long worldId;

    public long targetId;

    @NonNull
    public String inputHash = "";

    @NonNull
    public String responseJson = "";

    public long createdAt;
}
