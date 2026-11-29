package com.example.ifme;

public class WorldItem {
    private final String title;
    private final String date;
    private final String subtitle;
    private final int nodeCount;
    private final int months;

    private final boolean finished;

    public boolean isFinished() { return finished; }

    public WorldItem(String title, String date, String subtitle, int nodeCount, int months) {
        this.title = title;
        this.date = date;
        this.subtitle = subtitle;
        this.nodeCount = nodeCount;
        this.months = months;
    }

    public String getTitle() { return title; }
    public String getDate() { return date; }
    public String getSubtitle() { return subtitle; }
    public int getNodeCount() { return nodeCount; }
    public int getMonths() { return months; }
}