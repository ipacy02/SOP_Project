package com.analytics_insights_service.analytics_insights_service.service;

import analyticsService.*;
import com.analytics_insights_service.analytics_insights_service.model.SopReads;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

@Slf4j
@GrpcService
public class AnalyticsGrpcService extends AnalyticsServiceGrpc.AnalyticsServiceImplBase {

    private final SopReadsService sopReadsService;

    public AnalyticsGrpcService(SopReadsService sopReadsService) {
        this.sopReadsService = sopReadsService;
    }

    @Override
    public void getSopReads(GetSopReadsRequest request, StreamObserver<GetSopReadsResponse> responseObserver) {
        log.info("Fetching SOP reads by SOP id");
        try{
            String sopId = request.getSopId();
            SopReads sopReads = sopReadsService.getSopReads(sopId);

            GetSopReadsResponse response = GetSopReadsResponse.newBuilder()
                    .setSuccess(true)
                    .setReads(sopReads.getReads())
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

        }catch (Exception e) {
            log.error("Error fetching SOP reads by SOP id: ", e);
            GetSopReadsResponse response = GetSopReadsResponse.newBuilder()
                    .setSuccess(false)
                    .setErrorMessage("Failed to get SOP reads by SOP id: " + e.getMessage())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        }
    }
}
