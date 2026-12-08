package com.example.ifme.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

import java.util.ArrayList;
import java.util.List;

@Entity(
        tableName = "retrospects",
        foreignKeys = @ForeignKey(
                entity = NodeEntity.class,
                parentColumns = "id",
                childColumns = "nodeId",
                onDelete = ForeignKey.CASCADE)
)
public class RetrospectEntity {

    @PrimaryKey
    public long nodeId;

    @NonNull
    public List<String> values = new ArrayList<>();

    @NonNull
    public String customValue = "";

    @NonNull
    public String gain = "";

    @NonNull
    public String hardship = "";

    @NonNull
    public String loss = "";

    public int satisfaction;

    public long createdAt;
    public long updatedAt;

    @ColumnInfo(defaultValue = "0")
    public boolean isDraft;
}
