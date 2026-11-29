package com.example.ifme.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public abstract class WorldDao {

    @Insert
    public abstract long insertWorld(WorldEntity world);

    @Insert
    public abstract long insertNode(NodeEntity node);

    /** 세계와 메인 노드 2개를 한 번에 저장함. 중간에 실패하면 전부 취소됨. 새 세계 id 를 돌려줌. */
    @Transaction
    public long insertWorldWithMainNodes(WorldEntity world, NodeEntity node1, NodeEntity node2) {
        long worldId = insertWorld(world);
        node1.worldId = worldId;
        node1.parentNodeId = null;
        node1.isLeft = true;
        node2.worldId = worldId;
        node2.parentNodeId = null;
        node2.isLeft = false;
        insertNode(node1);
        insertNode(node2);
        return worldId;
    }

    @Query("SELECT * FROM worlds ORDER BY createdAt DESC")
    public abstract List<WorldEntity> getAllWorlds();

    /** 내 월드 목록: 모든 세계를 최신순으로, 각 세계의 노드 개수와 함께 가져옴. */
    @Query("SELECT worlds.*, "
            + "(SELECT COUNT(*) FROM nodes WHERE nodes.worldId = worlds.id) AS nodeCount "
            + "FROM worlds ORDER BY createdAt DESC")
    public abstract List<WorldWithNodeCount> getWorldsWithNodeCount();

    @Query("SELECT * FROM worlds WHERE id = :worldId")
    public abstract WorldEntity getWorld(long worldId);

    @Query("SELECT * FROM nodes WHERE worldId = :worldId ORDER BY id")
    public abstract List<NodeEntity> getNodes(long worldId);

    @Query("SELECT * FROM nodes WHERE id = :nodeId")
    public abstract NodeEntity getNode(long nodeId);

    @Query("SELECT COUNT(*) FROM nodes WHERE worldId = :worldId")
    public abstract int countNodes(long worldId);
}
