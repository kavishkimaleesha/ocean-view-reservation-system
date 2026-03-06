package com.oceanview.app.model;

public class RoomType {
    private final int id;
    private final String typeName;
    private final double ratePerNight;

    // ✅ NEW
    private final int capacity;

    // ✅ UPDATED constructor (now includes capacity)
    public RoomType(int id, String typeName, double ratePerNight, int capacity) {
        this.id = id;
        this.typeName = typeName;
        this.ratePerNight = ratePerNight;
        this.capacity = capacity;
    }

    public int getId() { return id; }
    public String getTypeName() { return typeName; }
    public double getRatePerNight() { return ratePerNight; }

    // ✅ NEW getter
    public int getCapacity() { return capacity; }
}