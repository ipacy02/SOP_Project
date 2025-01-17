package compliance_reporting_service.compliance_reporting_service.util;

public class NotFoundException extends RuntimeException{
    public NotFoundException(String message) {
        super(message);
    }
}
