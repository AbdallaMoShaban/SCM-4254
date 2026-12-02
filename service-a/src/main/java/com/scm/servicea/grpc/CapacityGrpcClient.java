package com.scm.servicea.grpc;

import com.scm.grpc.capacity.*;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Service;

@Service
public class CapacityGrpcClient {

    @GrpcClient("service-b")
    private CapacityServiceGrpc.CapacityServiceBlockingStub stub;

    public AvailabilityResponse getAvailability(String resourceId) {
        return stub.getAvailability(AvailabilityRequest.newBuilder().setResourceId(resourceId).build());
    }

    public CapacityMutationResponse reserveSeats(String enrolmentId, String resourceId, int seats) {
        return stub.reserveSeats(ReserveRequest.newBuilder()
                .setEnrolmentId(enrolmentId)
                .setResourceId(resourceId)
                .setSeats(seats)
                .build());
    }

    public CapacityMutationResponse adjustSeats(String enrolmentId, String resourceId, int oldSeats, int newSeats) {
        return stub.adjustSeats(AdjustRequest.newBuilder()
                .setEnrolmentId(enrolmentId)
                .setResourceId(resourceId)
                .setOldSeats(oldSeats)
                .setNewSeats(newSeats)
                .build());
    }

    public CapacityMutationResponse releaseSeats(String enrolmentId, String resourceId, int seats) {
        return stub.releaseSeats(ReleaseRequest.newBuilder()
                .setEnrolmentId(enrolmentId)
                .setResourceId(resourceId)
                .setSeats(seats)
                .build());
    }

    public ResetResponse resetCapacity() {
        return stub.resetCapacity(ResetRequest.newBuilder().build());
    }
}