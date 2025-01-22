package compliance_reporting_service.compliance_reporting_service.controller;

import compliance_reporting_service.compliance_reporting_service.dto.ReportDto;
import compliance_reporting_service.compliance_reporting_service.dto.ReportResponseDto;
import compliance_reporting_service.compliance_reporting_service.service.SOPReportService;
import compliance_reporting_service.compliance_reporting_service.util.Response;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class SOPReportController {

    private final SOPReportService reportService;


    @GetMapping
    public Response<List<ReportDto>> getAllReports(HttpServletRequest request) {

        UUID departmentId = UUID.fromString(request.getHeader("X-Department-Id"));
        String role = request.getHeader("X-User-Role");

        List<ReportDto> report = reportService.getReport(departmentId, role);
        return new Response<>(true,"Report fetched successfully", report);
    }

    @GetMapping("/{id}")
    public Response<ReportResponseDto> getReportById(@PathVariable String id) {
        ReportResponseDto report = reportService.getReportById(id);
        return new Response<>(true,"Report fetched successfully", report);
    }

}




