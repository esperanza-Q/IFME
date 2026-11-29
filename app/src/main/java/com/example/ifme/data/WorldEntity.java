package com.example.ifme.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "worlds")
public class WorldEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String title = "";

    @NonNull
    public String choice1 = "";

    @NonNull
    public String choice2 = "";

    public int periodValue;

    @NonNull
    public String periodUnit = "";

    public long createdAt;

    public boolean finished;
}
