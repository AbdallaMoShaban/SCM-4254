package com.scm.servicea.soap;

import com.scm.grpc.capacity.AvailabilityResponse;
import com.scm.servicea.grpc.CapacityGrpcClient;
import com.scm.soap.availability.GetAvailabilitySoapRequest;
import com.scm.soap.availability.GetAvailabilitySoapResponse;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint
public class AvailabilitySoapEndpoint {

    private static final String NAMESPACE = "http://scm.com/soap/availability";
    private final CapacityGrpcClient grpcClient;

    public AvailabilitySoapEndpoint(CapacityGrpcClient grpcClient) {
        this.grpcClient = grpcClient;
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "GetAvailabilitySoapRequest")
    @ResponsePayload
    public GetAvailabilitySoapResponse getAvailability(@RequestPayload GetAvailabilitySoapRequest request) {
        AvailabilityResponse grpcRes = grpcClient.getAvailability(request.getResourceId());
        if (!grpcRes.getExists()) {
            // رمي Exception هنا بيخلي Spring-WS يولد SOAP 1.1 Fault تلقائياً
            throw new IllegalArgumentException("Invalid resource ID: " + request.getResourceId());
        }
        GetAvailabilitySoapResponse res = new GetAvailabilitySoapResponse();
        res.setResourceId(grpcRes.getResourceId());
        res.setInitialCapacity(grpcRes.getInitialCapacity());
        res.setRemainingCapacity(grpcRes.getRemainingCapacity());
        return res;
    }
}