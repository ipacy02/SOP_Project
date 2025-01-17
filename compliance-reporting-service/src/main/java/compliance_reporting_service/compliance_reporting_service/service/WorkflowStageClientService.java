package compliance_reporting_service.compliance_reporting_service.service;

import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Service;
import sopWorkflowService.GetWorkflowStageInfoRequest;
import sopWorkflowService.GetWorkflowStageInfoResponse;
import sopWorkflowService.SopWorkflowServiceGrpc;

@Service
public class WorkflowStageClientService {
    @GrpcClient("sop-workflow-service")
    SopWorkflowServiceGrpc.SopWorkflowServiceBlockingStub sopWorkflowServiceBlockingStub;

    public GetWorkflowStageInfoResponse getWorkflowStageInfo(String userId,String sopId){
        return sopWorkflowServiceBlockingStub.getWorkflowStageInfo(
                GetWorkflowStageInfoRequest
                        .newBuilder()
                        .setUserId(userId)
                        .setSopId(sopId)
                        .build()
        );
    }
}
