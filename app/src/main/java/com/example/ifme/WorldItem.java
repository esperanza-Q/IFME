package com.example.ifme;

public class WorldItem {
    private final long id;          // DB의 세계 id (카드를 누르면 이 id로 트리 화면을 엶)
    private final String title;
    private final String date;
    private final String subtitle;
    private final int nodeCount;
    private final int months;

    private final boolean finished;

    public boolean isFinished() { return finished; }

    public WorldItem(long id, String title, String date, String subtitle, int nodeCount, int months, boolean finished) {
        this.id = id;
        this.title = title;
        this.date = date;
        this.subtitle = subtitle;
        this.nodeCount = nodeCount;
        this.months = months;
        this.finished = finished;
    }

    public long getId() { return id; }
    public String getTitle() { return title; }
    public String getDate() { return date; }
    public String getSubtitle() { return subtitle; }
    public int getNodeCount() { return nodeCount; }
    public int getMonths() { return months; }
}