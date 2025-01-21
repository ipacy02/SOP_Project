package com.analytics_insights_service.analytics_insights_service.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.mongodb.core.mapping.Document;
import jakarta.validation.constraints.*;

import java.util.Date;

@Document(collection = "feedbacks")
@Data
@NoArgsConstructor
public class FeedbackModel {

    @Id
    private String id;

    @NotBlank(message = "SOP ID cannot be blank")
    private String sopId;

    @NotBlank(message = "Title cannot be blank")
    private String title;

    @NotNull(message = "User Name cannot be null")
    private String userName;

    @NotNull(message = "Role cannot be null")
    private String role;

    @NotNull(message = "Department Name cannot be null")
    private String departmentName;

    @NotNull(message = "Profile Picture cannot be null")
    private String profilePic;

    @NotBlank(message = "Content cannot be blank")
    @Size(max = 1000, message = "Content must not exceed 1000 characters")
    private String content;

    @CreatedDate
    private Date timestamp;

    private Date lastModifiedDate;

    @Size(max = 1000, message = "Response must not exceed 1000 characters")
    private String response;

    // Constructor with all parameters
    public FeedbackModel(String sopId, String userName, String profilePic, String role,
                         String departmentName, String content, String response, String title) {
        this.sopId = sopId;
        this.userName = userName;
        this.profilePic = profilePic;
        this.content = content;
        this.response = response;
        this.title = title;
        this.role = role;
        this.departmentName = departmentName;
        this.timestamp = new Date();
        this.lastModifiedDate = new Date();
    }

    // Custom timestamp validation method
    public boolean isValidTimestamp() {
        return this.timestamp != null && this.timestamp.getYear() + 1900 > 1970;
    }

    // Method to update the timestamp
    public void updateTimestamp() {
        this.timestamp = new Date();
        this.lastModifiedDate = new Date();
    }

    // Method to update the last modified date
    public void updateLastModifiedDate() {
        this.lastModifiedDate = new Date();
    }
}

// Create a separate event listener class
