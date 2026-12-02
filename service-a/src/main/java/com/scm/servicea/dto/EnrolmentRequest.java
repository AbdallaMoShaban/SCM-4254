package com.scm.servicea.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class EnrolmentRequest {
    @NotBlank(message = "teamId is required")
    @Schema(example = "TEAM-ALPHA")
    private String teamId;

    @NotBlank(message = "resourceId is required")
    @Schema(example = "4254-R1")
    private String resourceId;

    @Min(value = 1, message = "At least 1 seat is required")
    @Max(value = 5, message = "Business Rule: Maximum 5 seats allowed per enrolment")
    @Schema(example = "3")
    private int seats;

    public String getTeamId() { return teamId; }
    public void setTeamId(String teamId) { this.teamId = teamId; }
    public String getResourceId() { return resourceId; }
    public void setResourceId(String resourceId) { this.resourceId = resourceId; }
    public int getSeats() { return seats; }
    public void setSeats(int seats) { this.seats = seats; }
}