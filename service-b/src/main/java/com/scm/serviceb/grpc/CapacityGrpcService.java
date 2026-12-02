package com.scm.serviceb.grpc;

import com.scm.grpc.capacity.*;
import com.scm.serviceb.config.AssignmentConfigLoader;
import com.scm.serviceb.model.CourseCapacity;
import io.grpc.stub.StreamObserver;
import jakarta.annotation.PostConstruct;
import net.devh.boot.grpc.server.service.GrpcService;

import java.io.IOException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@GrpcService
public class CapacityGrpcService extends CapacityServiceGrpc.CapacityServiceImplBase {

    private final AssignmentConfigLoader configLoader;
    private final Map<String, CourseCapacity> capacities = new ConcurrentHashMap<>();
    private final Set<String> activeEnrolments = ConcurrentHashMap.newKeySet();
    private final Set<String> releasedEnrolments = ConcurrentHashMap.newKeySet();

    public CapacityGrpcService(AssignmentConfigLoader configLoader) {
        this.configLoader = configLoader;
    }

    @PostConstruct
    public synchronized void init() throws IOException {
        capacities.clear();
        activeEnrolments.clear();
        releasedEnrolments.clear();
        capacities.putAll(configLoader.loadInitialCapacities());
    }

    @Override
    public void getAvailability(AvailabilityRequest request, StreamObserver<AvailabilityResponse> responseObserver) {
        String resourceId = request.getResourceId();
        CourseCapacity course = capacities.get(resourceId);

        if (course == null) {
            responseObserver.onNext(AvailabilityResponse.newBuilder()
                    .setExists(false)
                    .setResourceId(resourceId)
                    .setMessage("Resource not found: " + resourceId)
                    .build());
            responseObserver.onCompleted();
            return;
        }

        synchronized (course) {
            responseObserver.onNext(AvailabilityResponse.newBuilder()
                    .setExists(true)
                    .setResourceId(course.getResourceId())
                    .setInitialCapacity(course.getInitialCapacity())
                    .setRemainingCapacity(course.getRemainingCapacity())
                    .setMessage("OK")
                    .build());
        }
        responseObserver.onCompleted();
    }

    @Override
    public synchronized void reserveSeats(ReserveRequest request, StreamObserver<CapacityMutationResponse> responseObserver) {
        String enrolmentId = request.getEnrolmentId();
        String resourceId = request.getResourceId();
        int seats = request.getSeats();

        if (enrolmentId.isBlank() || resourceId.isBlank() || seats <= 0) {
            sendMutationError(responseObserver, resourceId, 0, "INVALID_INPUT", "Invalid reservation parameters");
            return;
        }

        CourseCapacity course = capacities.get(resourceId);
        if (course == null) {
            sendMutationError(responseObserver, resourceId, 0, "NOT_FOUND", "Resource not found: " + resourceId);
            return;
        }

        if (activeEnrolments.contains(enrolmentId)) {
            sendMutationError(responseObserver, resourceId, course.getRemainingCapacity(), "DUPLICATE_RESERVATION", "Enrolment already reserved: " + enrolmentId);
            return;
        }

        if (course.getRemainingCapacity() < seats) {
            sendMutationError(responseObserver, resourceId, course.getRemainingCapacity(), "INSUFFICIENT_CAPACITY", "Not enough seats available");
            return;
        }

        course.setRemainingCapacity(course.getRemainingCapacity() - seats);
        activeEnrolments.add(enrolmentId);

        responseObserver.onNext(CapacityMutationResponse.newBuilder()
                .setSuccess(true)
                .setResourceId(resourceId)
                .setRemainingCapacity(course.getRemainingCapacity())
                .setMessage("Seats reserved successfully")
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public synchronized void adjustSeats(AdjustRequest request, StreamObserver<CapacityMutationResponse> responseObserver) {
        String enrolmentId = request.getEnrolmentId();
        String resourceId = request.getResourceId();
        int oldSeats = request.getOldSeats();
        int newSeats = request.getNewSeats();

        if (enrolmentId.isBlank() || resourceId.isBlank() || oldSeats <= 0 || newSeats <= 0) {
            sendMutationError(responseObserver, resourceId, 0, "INVALID_INPUT", "Invalid adjustment parameters");
            return;
        }

        CourseCapacity course = capacities.get(resourceId);
        if (course == null) {
            sendMutationError(responseObserver, resourceId, 0, "NOT_FOUND", "Resource not found: " + resourceId);
            return;
        }

        if (!activeEnrolments.contains(enrolmentId)) {
            sendMutationError(responseObserver, resourceId, course.getRemainingCapacity(), "ENROLMENT_NOT_ACTIVE", "Active enrolment not found: " + enrolmentId);
            return;
        }

        int diff = newSeats - oldSeats; // موجب لو محتاج مقاعد زيادة، سالب لو بيقلل
        if (diff > 0 && course.getRemainingCapacity() < diff) {
            sendMutationError(responseObserver, resourceId, course.getRemainingCapacity(), "INSUFFICIENT_CAPACITY", "Not enough seats for update");
            return;
        }

        course.setRemainingCapacity(course.getRemainingCapacity() - diff);

        responseObserver.onNext(CapacityMutationResponse.newBuilder()
                .setSuccess(true)
                .setResourceId(resourceId)
                .setRemainingCapacity(course.getRemainingCapacity())
                .setMessage("Seats adjusted successfully")
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public synchronized void releaseSeats(ReleaseRequest request, StreamObserver<CapacityMutationResponse> responseObserver) {
        String enrolmentId = request.getEnrolmentId();
        String resourceId = request.getResourceId();
        int seats = request.getSeats();

        if (enrolmentId.isBlank() || resourceId.isBlank() || seats <= 0) {
            sendMutationError(responseObserver, resourceId, 0, "INVALID_INPUT", "Invalid release parameters");
            return;
        }

        CourseCapacity course = capacities.get(resourceId);
        if (course == null) {
            sendMutationError(responseObserver, resourceId, 0, "NOT_FOUND", "Resource not found: " + resourceId);
            return;
        }

        if (releasedEnrolments.contains(enrolmentId)) {
            sendMutationError(responseObserver, resourceId, course.getRemainingCapacity(), "DUPLICATE_RELEASE", "Seats already released for enrolment: " + enrolmentId);
            return;
        }

        if (!activeEnrolments.contains(enrolmentId)) {
            sendMutationError(responseObserver, resourceId, course.getRemainingCapacity(), "ENROLMENT_NOT_ACTIVE", "Enrolment is not active: " + enrolmentId);
            return;
        }

        course.setRemainingCapacity(course.getRemainingCapacity() + seats);
        activeEnrolments.remove(enrolmentId);
        releasedEnrolments.add(enrolmentId);

        responseObserver.onNext(CapacityMutationResponse.newBuilder()
                .setSuccess(true)
                .setResourceId(resourceId)
                .setRemainingCapacity(course.getRemainingCapacity())
                .setMessage("Seats released successfully")
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public synchronized void resetCapacity(ResetRequest request, StreamObserver<ResetResponse> responseObserver) {
        try {
            init();
            responseObserver.onNext(ResetResponse.newBuilder()
                    .setSuccess(true)
                    .setMessage("Capacities reset to initial values from config")
                    .build());
        } catch (IOException e) {
            responseObserver.onNext(ResetResponse.newBuilder()
                    .setSuccess(false)
                    .setMessage("Failed to reset: " + e.getMessage())
                    .build());
        }
        responseObserver.onCompleted();
    }

    private void sendMutationError(StreamObserver<CapacityMutationResponse> observer,
                                   String resourceId, int remaining, String code, String msg) {
        observer.onNext(CapacityMutationResponse.newBuilder()
                .setSuccess(false)
                .setResourceId(resourceId)
                .setRemainingCapacity(remaining)
                .setErrorCode(code)
                .setMessage(msg)
                .build());
        observer.onCompleted();
    }
}