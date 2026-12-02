package com.example.ifme.data;

import androidx.room.Embedded;

public class WorldWithNodeCount {

    @Embedded
    public WorldEntity world;

    public int nodeCount;
}
