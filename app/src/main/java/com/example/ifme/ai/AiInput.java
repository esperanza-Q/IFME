package com.example.ifme.ai;

import com.example.ifme.data.NodeEntity;
import com.example.ifme.data.RetrospectEntity;
import com.example.ifme.data.WorldDao;
import com.example.ifme.data.WorldEntity;
import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public final class AiInput {

    private AiInput() {
    }

    public static class World {
        @SerializedName("world_id")
        public long worldId;
        public String title;
        public String choice1;
        public String choice2;
        @SerializedName("period_value")
        public int periodValue;
        @SerializedName("period_unit")
        public String periodUnit;
        @SerializedName("created_at")
        public long createdAt;
        public boolean finished;

        public static World from(WorldEntity w) {
            World in = new World();
            in.worldId = w.id;
            in.title = w.title;
            in.choice1 = w.choice1;
            in.choice2 = w.choice2;
            in.periodValue = w.periodValue;
            in.periodUnit = w.periodUnit;
            in.createdAt = w.createdAt;
            in.finished = w.finished;
            return in;
        }
    }

    public static class Node {
        @SerializedName("node_id")
        public long nodeId;
        @SerializedName("parent_node_id")
        public Long parentNodeId;
        public int depth;
        public String title;
        public List<String> values;
        public String expect;
        public String worry;
        public int satisfaction;
        public boolean selected;
        @SerializedName("selected_at")
        public Long selectedAt;
        public Retrospect retrospect;

        public static Node from(NodeEntity n, int depth, RetrospectEntity retrospect) {
            Node in = new Node();
            in.nodeId = n.id;
            in.parentNodeId = n.parentNodeId;
            in.depth = depth;
            in.title = n.title;
            in.values = new ArrayList<>(n.values);
            in.expect = n.expect;
            in.worry = n.worry;
            in.satisfaction = n.satisfaction;
            in.selected = n.selectedAt != null;
            in.selectedAt = n.selectedAt;
            in.retrospect = retrospect == null ? null : Retrospect.from(retrospect);
            return in;
        }
    }

    public static class Retrospect {
        public List<String> values;
        public String gain;
        public String hardship;
        public int satisfaction;
        @SerializedName("updated_at")
        public long updatedAt;

        public static Retrospect from(RetrospectEntity r) {
            Retrospect in = new Retrospect();
            in.values = new ArrayList<>(r.values);
            in.gain = r.gain;
            in.hardship = r.hardship;
            in.satisfaction = r.satisfaction;
            in.updatedAt = r.updatedAt;
            return in;
        }
    }

    public static int depthOf(WorldDao dao, NodeEntity node) {
        int depth = 1;
        Long parentId = node.parentNodeId;
        while (parentId != null && depth < 1000) {
            NodeEntity parent = dao.getNode(parentId);
            if (parent == null) break;
            depth++;
            parentId = parent.parentNodeId;
        }
        return depth;
    }
}
