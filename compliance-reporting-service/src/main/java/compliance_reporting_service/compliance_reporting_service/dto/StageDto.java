package compliance_reporting_service.compliance_reporting_service.dto;

import lombok.*;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StageDto {
    private String name;
    private String profilePictureUrl;
    private List<CommentDto> comments;
}