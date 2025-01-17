package compliance_reporting_service.compliance_reporting_service.dto;

import lombok.*;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportDto {
    private String id;
    private String sopId;
    private StageDto author;
    private String title;
    private String visibility;
    private int reads;
    private int numberOfVersions;
    private Date createdAt;
    private Date updatedAt;
}
