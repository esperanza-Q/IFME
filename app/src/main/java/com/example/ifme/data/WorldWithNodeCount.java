package com.example.ifme.data;

import androidx.room.Embedded;

/** 내 월드 목록용: 세계 정보 + 그 세계의 노드 개수. (테이블이 아니라 조회 결과를 담는 클래스) */
public class WorldWithNodeCount {

    @Embedded
    public WorldEntity world;

    public int nodeCount;
}
