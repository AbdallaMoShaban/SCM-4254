package com.scm.servicea.rest;

import com.scm.grpc.capacity.CapacityMutationResponse;
import com.scm.servicea.dto.EnrolmentRequest;
import com.scm.servicea.grpc.CapacityGrpcClient;
import com.scm.servicea.model.Enrolment;
import com.scm.servicea.websocket.CourseNotificationHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api")
@SecurityRequirement(name = "bearerAuth")
public class EnrolmentController {

    private final Map<String, Enrolment> enrolments = new ConcurrentHashMap<>();
    private final CapacityGrpcClient grpcClient;
    private final CourseNotificationHandler wsHandler;

    public EnrolmentController(CapacityGrpcClient grpcClient, CourseNotificationHandler wsHandler) {
        this.grpcClient = grpcClient;
        this.wsHandler = wsHandler;
    }

    @PostMapping("/enrolments")
    @Operation(summary = "Create a new course enrolment")
    public ResponseEntity<?> create(@Valid @RequestBody EnrolmentRequest req) {
        // Business Rule: One active enrolment per team per course
        boolean alreadyActive = enrolments.values().stream()
                .anyMatch(e -> "ACTIVE".equals(e.getStatus())
                        && e.getTeamId().equalsIgnoreCase(req.getTeamId())
                        && e.getResourceId().equalsIgnoreCase(req.getResourceId()));
        if (alreadyActive) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Business Rule Violation: Team already has an active enrolment in this course"));
        }

        String id = "ENR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        try {
            CapacityMutationResponse grpcRes = grpcClient.reserveSeats(id, req.getResourceId(), req.getSeats());
            if (!grpcRes.getSuccess()) {
                HttpStatus status = "NOT_FOUND".equals(grpcRes.getErrorCode()) ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
                return ResponseEntity.status(status).body(Map.of("error", grpcRes.getMessage()));
            }

            Enrolment enrolment = new Enrolment(id, req.getTeamId(), req.getResourceId(), req.getSeats());
            enrolments.put(id, enrolment);
            wsHandler.broadcastEvent(id, req.getResourceId(), "CREATED", grpcRes.getRemainingCapacity());

            return ResponseEntity.status(HttpStatus.CREATED).body(enrolment);
        } catch (Exception e) {
            // إذا وقعت Service B لا يتم حفظ أي شيء
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Capacity service unavailable; state unchanged"));
        }
    }

    @GetMapping("/enrolments/{id}")
    @Operation(summary = "Get enrolment by ID")
    public ResponseEntity<?> getById(@PathVariable String id) {
        Enrolment e = enrolments.get(id);
        return (e == null) ? ResponseEntity.notFound().build() : ResponseEntity.ok(e);
    }

    @PutMapping("/enrolments/{id}")
    @Operation(summary = "Update enrolment seats (ADMIN only)")
    public ResponseEntity<?> update(@PathVariable String id, @Valid @RequestBody EnrolmentRequest req) {
        Enrolment existing = enrolments.get(id);
        if (existing == null || !"ACTIVE".equals(existing.getStatus())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Active enrolment not found"));
        }

        try {
            CapacityMutationResponse grpcRes = grpcClient.adjustSeats(id, existing.getResourceId(), existing.getSeats(), req.getSeats());
            if (!grpcRes.getSuccess()) {
                return ResponseEntity.badRequest().body(Map.of("error", grpcRes.getMessage()));
            }

            existing.setSeats(req.getSeats());
            wsHandler.broadcastEvent(id, existing.getResourceId(), "UPDATED", grpcRes.getRemainingCapacity());
            return ResponseEntity.ok(existing);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Capacity service unavailable; state unchanged"));
        }
    }

    @DeleteMapping("/enrolments/{id}")
    @Operation(summary = "Cancel enrolment and release seats (ADMIN only)")
    public ResponseEntity<?> delete(@PathVariable String id) {
        Enrolment existing = enrolments.get(id);
        if (existing == null || !"ACTIVE".equals(existing.getStatus())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Active enrolment not found"));
        }

        try {
            CapacityMutationResponse grpcRes = grpcClient.releaseSeats(id, existing.getResourceId(), existing.getSeats());
            if (!grpcRes.getSuccess()) {
                return ResponseEntity.badRequest().body(Map.of("error", grpcRes.getMessage()));
            }

            existing.setStatus("CANCELLED");
            wsHandler.broadcastEvent(id, existing.getResourceId(), "CANCELLED", grpcRes.getRemainingCapacity());
            return ResponseEntity.ok(existing);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Capacity service unavailable; state unchanged"));
        }
    }

    @PostMapping("/reset")
    @Operation(summary = "Reset initial data")
    public ResponseEntity<?> reset() {
        enrolments.clear();
        grpcClient.resetCapacity();
        return ResponseEntity.ok(Map.of("status", "Reset completed"));
    }
}