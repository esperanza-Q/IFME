package com.example.ifme.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public abstract class WorldDao {

    @Insert
    public abstract long insertWorld(WorldEntity world);

    @Insert
    public abstract long insertNode(NodeEntity node);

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

    @Query("SELECT worlds.*, "
            + "(SELECT COUNT(*) FROM nodes WHERE nodes.worldId = worlds.id) AS nodeCount "
            + "FROM worlds ORDER BY createdAt DESC")
    public abstract List<WorldWithNodeCount> getWorldsWithNodeCount();

    @Query("SELECT worlds.*, "
            + "(SELECT COUNT(*) FROM nodes WHERE nodes.worldId = worlds.id) AS nodeCount "
            + "FROM worlds ORDER BY createdAt DESC, id DESC LIMIT :limit")
    public abstract List<WorldWithNodeCount> getRecentWorldsWithNodeCount(int limit);

    @Query("SELECT COUNT(*) FROM worlds WHERE finished = :finished")
    public abstract int countWorlds(boolean finished);

    @Query("SELECT * FROM worlds WHERE id = :worldId")
    public abstract WorldEntity getWorld(long worldId);

    @Query("SELECT * FROM nodes WHERE worldId = :worldId ORDER BY id")
    public abstract List<NodeEntity> getNodes(long worldId);

    @Query("SELECT * FROM nodes WHERE id = :nodeId")
    public abstract NodeEntity getNode(long nodeId);

    @Query("SELECT COUNT(*) FROM nodes WHERE worldId = :worldId AND parentNodeId IS :parentNodeId "
            + "AND id != :nodeId AND selectedAt IS NOT NULL")
    abstract int countSelectedSiblings(long worldId, Long parentNodeId, long nodeId);

    @Query("UPDATE nodes SET selectedAt = :selectedAt WHERE id = :nodeId")
    abstract void setSelectedAt(long nodeId, long selectedAt);

    @Transaction
    public boolean selectNode(long nodeId, long selectedAt) {
        NodeEntity node = getNode(nodeId);
        if (node == null) return false;
        if (node.selectedAt != null) return true;
        if (countSelectedSiblings(node.worldId, node.parentNodeId, nodeId) > 0) return false;
        setSelectedAt(nodeId, selectedAt);
        return true;
    }

    @Query("SELECT COUNT(*) FROM nodes WHERE worldId = :worldId")
    public abstract int countNodes(long worldId);

    @Query("SELECT * FROM retrospects WHERE nodeId = :nodeId")
    public abstract RetrospectEntity getRetrospect(long nodeId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract void upsertRetrospect(RetrospectEntity retrospect);

    @Transaction
    public void saveRetrospect(RetrospectEntity retrospect, long now) {
        RetrospectEntity old = getRetrospect(retrospect.nodeId);
        retrospect.createdAt = old != null ? old.createdAt : now;
        retrospect.updatedAt = now;
        upsertRetrospect(retrospect);
    }

    @Query("UPDATE worlds SET finished = 1 WHERE id = :worldId")
    abstract void finishWorld(long worldId);

    @Transaction
    public long saveRetrospectAndFinishWorldIfMain(RetrospectEntity retrospect, long now) {
        retrospect.isDraft = false;
        saveRetrospect(retrospect, now);
        NodeEntity node = getNode(retrospect.nodeId);
        if (node == null || node.parentNodeId != null) return -1;
        finishWorld(node.worldId);
        return node.worldId;
    }

    @Transaction
    public boolean saveRetrospectDraft(RetrospectEntity retrospect, long now) {
        RetrospectEntity old = getRetrospect(retrospect.nodeId);
        if (old != null && !old.isDraft) return false;
        retrospect.isDraft = true;
        saveRetrospect(retrospect, now);
        return true;
    }

    @Query("SELECT * FROM world_summaries WHERE worldId = :worldId")
    public abstract WorldSummaryEntity getWorldSummary(long worldId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract void upsertWorldSummary(WorldSummaryEntity summary);

    @Query("SELECT COUNT(*) FROM retrospects JOIN nodes ON nodes.id = retrospects.nodeId "
            + "WHERE nodes.worldId = :worldId AND retrospects.isDraft = 0")
    public abstract int countRetrospects(long worldId);

    @Query("DELETE FROM world_summaries WHERE worldId = :worldId")
    public abstract void deleteWorldSummary(long worldId);
}
