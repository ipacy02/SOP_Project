package compliance_reporting_service.compliance_reporting_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SopVersionDto {
    Float versionNumber;
    Boolean currentVersion;
    private Date createdAt;
    private Date updatedAt;
}
