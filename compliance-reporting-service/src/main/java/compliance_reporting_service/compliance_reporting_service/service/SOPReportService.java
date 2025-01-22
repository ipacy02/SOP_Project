package compliance_reporting_service.compliance_reporting_service.service;

import analyticsService.GetSopReadsResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import compliance_reporting_service.compliance_reporting_service.dto.*;
import compliance_reporting_service.compliance_reporting_service.model.SOPReport;
import compliance_reporting_service.compliance_reporting_service.repository.SOPReportRepository;
import compliance_reporting_service.compliance_reporting_service.util.exception.CustomException;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import sopVersionService.GetSopVersionsResponse;
import sopVersionService.SopVersion;
import sopWorkflowService.Comments;
import sopWorkflowService.GetWorkflowStageInfoResponse;
import userService.getUserInfoResponse;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class SOPReportService {

    private static final Logger log = LoggerFactory.getLogger(SOPReportService.class);
    private static final int MAX_RETRY_ATTEMPTS = 3;
    private static final long RETRY_DELAY_MS = 1000;

    private final SOPReportRepository repository;
    private final VersionClientService versionClientService;
    private final UserInfoClientService userInfoClientService;
    private final WorkflowStageClientService workflowStageClientService;
    private final AnalyticsClientService analyticsClientService;
    private final ObjectMapper objectMapper;

    @Autowired
    public SOPReportService(SOPReportRepository repository,
                            VersionClientService versionClientService,
                            UserInfoClientService userInfoClientService, WorkflowStageClientService workflowStageClientService, AnalyticsClientService analyticsClientService) {
        this.repository = repository;
        this.versionClientService = versionClientService;
        this.userInfoClientService = userInfoClientService;
        this.workflowStageClientService = workflowStageClientService;
        this.analyticsClientService = analyticsClientService;
        this.objectMapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @KafkaListener(
            topics = "sop-created",
            groupId = "compliance-reporting-service"
    )
    public void reportCreatedListener(String data) {
        log.info("Received SOP created event: {}", data);
        try {
            SOPDto sopDto = objectMapper.readValue(data, SOPDto.class);

            // Validate required fields
            if (!isValidSOPDto(sopDto)) {
                log.error("Invalid SOP DTO received: {}", data);
                return;
            }

            SOPReport sopReport = createSOPReportFromDto(sopDto);
            repository.save(sopReport);
            log.info("Successfully saved SOP report: {}", sopReport.getId());

        } catch (JsonProcessingException e) {
            log.error("Error parsing SOP created event: {}", e.getMessage(), e);
        } catch (Exception e) {
            log.error("Unexpected error processing SOP created event: {}", e.getMessage(), e);
        }
    }

    private boolean isValidSOPDto(SOPDto sopDto) {
        if (sopDto == null) return false;
        if (sopDto.getId() == null) {
            log.error("SOP DTO missing required field: id");
            return false;
        }
        if (sopDto.getTitle() == null || sopDto.getTitle().trim().isEmpty()) {
            log.warn("SOP DTO missing title, will use default");
        }
        return true;
    }

    private SOPReport createSOPReportFromDto(SOPDto sopDto) {
        SOPReport sopReport = new SOPReport();
        sopReport.setId(new ObjectId().toString());
        sopReport.setSopId(sopDto.getId());
        sopReport.setTitle(sopDto.getTitle() != null ? sopDto.getTitle().trim() : "Untitled SOP");
        sopReport.setVisibility(sopDto.getVisibility());
        sopReport.setDepartmentId(sopDto.getDepartmentId());
        sopReport.setCreatedAt(sopDto.getCreatedAt());
        sopReport.setCategory(sopDto.getCategory());
        sopReport.setUpdatedAt(sopDto.getUpdatedAt());
        sopReport.setAuthorId(sopDto.getAuthorId());
        sopReport.setReviewers(sopDto.getReviewers() != null ? sopDto.getReviewers() : new ArrayList<>());
        sopReport.setApproverId(sopDto.getApproverId());
        return sopReport;
    }

    public List<ReportDto> getReport(UUID departmentId, String role) {
        List<SOPReport> sopReports = ("admin".equalsIgnoreCase(role) || "audit".equalsIgnoreCase(role))
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findAllByDepartmentIdOrderByCreatedAtDesc(departmentId);

        List<ReportDto> reportResponseDtos = new ArrayList<>();

        for (SOPReport report : sopReports) {
                reportResponseDtos.add(mapReportToReportDto(report));

        }

        return reportResponseDtos;
    }

    public ReportResponseDto getReportById(String reportId) {
        SOPReport sopReport = repository.findById(reportId)
                .orElseThrow(() -> new RuntimeException("Report not found: " + reportId));

        return mapReportToReportResponseDTO(sopReport);
    }

    public ReportResponseDto mapReportToReportResponseDTO(SOPReport sopReport) {
        try {

            StageDto authorDto = generateStageDto(sopReport.getAuthorId(), sopReport.getSopId());
            StageDto approverDto = generateStageDto(sopReport.getApproverId(), sopReport.getSopId());
            List<StageDto> reviewersDto = new ArrayList<>();
            for (UUID reviewerId : sopReport.getReviewers()) {
                reviewersDto.add(generateStageDto(reviewerId, sopReport.getSopId()));
            }

           List<SopVersionDto> versions = getSopVersions(sopReport.getSopId());

            GetSopReadsResponse reads = analyticsClientService.getSopReads(sopReport.getSopId());

            if(!reads.getSuccess()){
                log.error("Error getting reads for sop {}", sopReport.getSopId());
            }

            return ReportResponseDto.builder()
                    .reportId(sopReport.getId())
                    .sopId(sopReport.getSopId())
                    .title(sopReport.getTitle())
                    .category(sopReport.getCategory())
                    .visibility(sopReport.getVisibility())
                    .reviewers(reviewersDto)
                    .approver(approverDto)
                    .author(authorDto)
                    .versions(versions)
                    .reads(reads.getReads())
                    .createdAt(sopReport.getCreatedAt())
                    .updatedAt(sopReport.getUpdatedAt())
                    .build();
        } catch (Exception e) {
            log.error("Error mapping report to response DTO: {}", e.getMessage());
            throw new CustomException(e.getMessage());
        }
    }

    public ReportDto mapReportToReportDto(SOPReport sopReport) {
        try {
            StageDto authorDto = generateStageDto(sopReport.getAuthorId(), sopReport.getSopId());

            List<SopVersionDto> versions = getSopVersions(sopReport.getSopId());

            GetSopReadsResponse reads = analyticsClientService.getSopReads(sopReport.getSopId());

            if(!reads.getSuccess()){
                log.error("Error getting reads for sop {}", sopReport.getSopId());
            }

            return ReportDto.builder()
                    .id(sopReport.getId())
                    .sopId(sopReport.getSopId())
                    .title(sopReport.getTitle())
                    .visibility(sopReport.getVisibility())
                    .author(authorDto)
                    .numberOfVersions(versions.size())
                    .reads(reads.getReads())
                    .createdAt(sopReport.getCreatedAt())
                    .updatedAt(sopReport.getUpdatedAt())
                    .build();
        } catch (Exception e) {
            log.error("Error mapping report to report DTO: {}", e.getMessage());
            throw new CustomException(e.getMessage());
        }
    }

    public StageDto generateStageDto(UUID userId, String sopId) {

        if(userId == null){
            return null;
        }

        getUserInfoResponse userInfo = userInfoClientService.getUserInfo(userId.toString());

        GetWorkflowStageInfoResponse stageInfo = workflowStageClientService.getWorkflowStageInfo(userId.toString(), sopId);

        if(!stageInfo.getSuccess()){
            log.error("Error getting stage info for user {} and sop {}", userId, sopId);
        }

        List<CommentDto> comments = new ArrayList<>();

        for(Comments comment : stageInfo.getCommentsList()){
            CommentDto commentDto = CommentDto.builder()
                    .comment(comment.getComment())
                    .createdAt(parseDate(comment.getCreatedAt()))
                    .build();
            comments.add(commentDto);
        }


        return StageDto.builder()
                .name(userInfo.getName())
                .profilePictureUrl(userInfo.getProfilePictureUrl())
                .comments(comments)
                .build();
    }

    private List<SopVersionDto> getSopVersions(String sopId) {
        GetSopVersionsResponse versionsResponse = versionClientService.getSopVersions(sopId);

        List<SopVersionDto> sopVersionDtos = new ArrayList<>();

        for(SopVersion version: versionsResponse.getVersionsList()){
            SopVersionDto sopVersionDto = SopVersionDto.builder()
                    .versionNumber(version.getVersionNumber())
                    .currentVersion(version.getCurrentVersion())
                    .createdAt(parseDate(version.getCreatedAt()))
                    .build();
            sopVersionDtos.add(sopVersionDto);
        }

        return sopVersionDtos;

    }


    private Date parseDate(String dateStr) {
        try {
            return new SimpleDateFormat("EEE MMM dd HH:mm:ss zzz yyyy").parse(dateStr);
        } catch (ParseException e) {
            log.error("Error parsing date: {}", e.getMessage());
            return null;
        }
    }
}