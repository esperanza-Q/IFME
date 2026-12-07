package com.example.ifme.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

import java.util.ArrayList;
import java.util.List;

@Entity(
        tableName = "world_summaries",
        foreignKeys = @ForeignKey(
                entity = WorldEntity.class,
                parentColumns = "id",
                childColumns = "worldId",
                onDelete = ForeignKey.CASCADE)
)
public class WorldSummaryEntity {

    @PrimaryKey
    public long worldId;

    @NonNull
    public String worldTitle = "";

    @NonNull
    public String chosenTitle = "";
    public int expectScore;
    public int realScore;
    @NonNull
    public String expectBody = "";
    @NonNull
    public String worryBody = "";
    @NonNull
    public String oneLine = "";

    @NonNull
    public String otherTitle = "";
    public int otherScore;
    @NonNull
    public String chosenBullets = "";
    @NonNull
    public String otherBullets = "";
    @NonNull
    public List<String> chosenTags = new ArrayList<>();
    @NonNull
    public List<String> otherTags = new ArrayList<>();

    public long createdAt;
}
