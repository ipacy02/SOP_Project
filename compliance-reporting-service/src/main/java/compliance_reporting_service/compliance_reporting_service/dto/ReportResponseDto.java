package compliance_reporting_service.compliance_reporting_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportResponseDto {
    private String reportId;
    private String sopId;
    private String title;
    private String category;
    private String visibility;
    private List<StageDto> reviewers;
    private StageDto approver;
    private StageDto author;
    private List<SopVersionDto> versions;
    private int reads;

    private Date createdAt;
    private Date updatedAt;
}