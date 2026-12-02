package com.scm.servicea.model;

public class Enrolment {
    private String id;
    private String teamId;
    private String resourceId;
    private int seats;
    private String status; // ACTIVE or CANCELLED

    public Enrolment(String id, String teamId, String resourceId, int seats) {
        this.id = id;
        this.teamId = teamId;
        this.resourceId = resourceId;
        this.seats = seats;
        this.status = "ACTIVE";
    }

    public String getId() { return id; }
    public String getTeamId() { return teamId; }
    public String getResourceId() { return resourceId; }
    public int getSeats() { return seats; }
    public void setSeats(int seats) { this.seats = seats; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}