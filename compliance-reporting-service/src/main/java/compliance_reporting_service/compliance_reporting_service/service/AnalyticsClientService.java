package compliance_reporting_service.compliance_reporting_service.service;

import analyticsService.AnalyticsServiceGrpc;
import analyticsService.GetSopReadsRequest;
import analyticsService.GetSopReadsResponse;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsClientService {

    @GrpcClient("analytics-insights-service")
    AnalyticsServiceGrpc.AnalyticsServiceBlockingStub analyticsServiceBlockingStub;

    public GetSopReadsResponse getSopReads(String sopId){
        return analyticsServiceBlockingStub.getSopReads(
                GetSopReadsRequest
                        .newBuilder()
                        .setSopId(sopId)
                        .build()
        );
    }
}
