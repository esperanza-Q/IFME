package com.example.ifme.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.ArrayList;
import java.util.List;

@Entity(
        tableName = "nodes",
        foreignKeys = @ForeignKey(
                entity = WorldEntity.class,
                parentColumns = "id",
                childColumns = "worldId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("worldId"), @Index("parentNodeId")}
)
public class NodeEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long worldId;

    @Nullable
    public Long parentNodeId;

    public boolean isLeft;

    @NonNull
    public String title = "";

    @NonNull
    public List<String> values = new ArrayList<>();

    @NonNull
    public String expect = "";

    @NonNull
    public String worry = "";

    @NonNull
    public String giveUp = "";

    public int satisfaction;

    @Nullable
    public Long selectedAt;
}
