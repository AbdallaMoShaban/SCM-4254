package com.scm.serviceb.model;

public class CourseCapacity {
    private final String resourceId;
    private final String name;
    private final int initialCapacity;
    private int remainingCapacity;

    public CourseCapacity(String resourceId, String name, int initialCapacity) {
        this.resourceId = resourceId;
        this.name = name;
        this.initialCapacity = initialCapacity;
        this.remainingCapacity = initialCapacity;
    }

    public String getResourceId() { return resourceId; }
    public String getName() { return name; }
    public int getInitialCapacity() { return initialCapacity; }
    public int getRemainingCapacity() { return remainingCapacity; }
    public void setRemainingCapacity(int remainingCapacity) { this.remainingCapacity = remainingCapacity; }
}