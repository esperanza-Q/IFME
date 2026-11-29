package com.example.ifme.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.ArrayList;
import java.util.List;

/**
 * 트리의 노드 한 개 (선택지).
 * 메인 노드 2개는 parentNodeId == null 이고, isLeft 로 선택지1(true) / 선택지2(false)를 구분함.
 * 이후 트리 화면에서 추가하는 하위 노드는 parentNodeId 에 부모 노드 id 를 넣으면 됨.
 */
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

    public long worldId;           // 속한 세계

    @Nullable
    public Long parentNodeId;      // 부모 노드 (메인 노드는 null)

    public boolean isLeft;         // 부모 기준 왼쪽(선택지1) / 오른쪽(선택지2)

    @NonNull
    public String title = "";      // 노드 이름 (예: 취업하기)

    @NonNull
    public List<String> values = new ArrayList<>(); // 중요하게 생각하는 가치 (최대 3개)

    @NonNull
    public String expect = "";     // 기대하는 점

    @NonNull
    public String worry = "";      // 걱정되는 점

    @NonNull
    public String giveUp = "";     // 포기해야 할 것

    public int satisfaction;       // 예상 만족도 (1~10)
}
