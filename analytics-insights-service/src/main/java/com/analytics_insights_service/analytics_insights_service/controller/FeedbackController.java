package com.analytics_insights_service.analytics_insights_service.controller;

import com.analytics_insights_service.analytics_insights_service.dto.ApiResponse;
import com.analytics_insights_service.analytics_insights_service.model.FeedbackModel;
import com.analytics_insights_service.analytics_insights_service.service.FeedbackService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller for handling feedback-related operations.
 */
@RestController
@RequestMapping("/api/v1/feedback")
public class FeedbackController {

    private static final Logger log = LoggerFactory.getLogger(FeedbackController.class);

    private final FeedbackService feedbackService;

    @Autowired
    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    /**
     * Create feedback for a specific SOP.
     *
     * @param sopId SOP ID for which feedback is being created
     * @param feedbackModel Feedback data to be created
     * @param request HTTP request containing user information
     * @return ResponseEntity containing the created feedback or error response
     */
    @PutMapping("/{sopId}")
    public ResponseEntity<ApiResponse<FeedbackModel>> createFeedback(
            @PathVariable String sopId,
            @RequestBody FeedbackModel feedbackModel,
            HttpServletRequest request) {
        try {
            log.info("Creating feedback for SOP ID: {}", sopId);
            ResponseEntity<ApiResponse<FeedbackModel>> response = feedbackService.createFeedback(sopId, feedbackModel, request);
            log.info("Successfully processed feedback creation request for SOP ID: {}", sopId);
            return response;
        } catch (Exception e) {
            log.error("Error creating feedback for SOP ID {}: {}", sopId, e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(new ApiResponse<>("Failed to create feedback: " + e.getMessage(), null));
        }
    }

    /**
     * Retrieve all feedbacks for a specific SOP.
     *
     * @param sopId SOP ID to fetch feedbacks for
     * @return ResponseEntity containing list of feedbacks or error response
     */
    @GetMapping("/sop/{sopId}")
    public ResponseEntity<ApiResponse<List<FeedbackModel>>> getFeedbacksBySopId(
            @PathVariable String sopId) {
        try {
            log.info("Fetching feedbacks for SOP ID: {}", sopId);
            ResponseEntity<ApiResponse<List<FeedbackModel>>> response = feedbackService.getFeedbacksBySopId(sopId);
            log.info("Successfully retrieved feedbacks for SOP ID: {}", sopId);
            return response;
        } catch (Exception e) {
            log.error("Error fetching feedbacks for SOP ID {}: {}", sopId, e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(new ApiResponse<>("Failed to fetch feedbacks: " + e.getMessage(), null));
        }
    }

    /**
     * Retrieve a specific feedback by its ID.
     *
     * @param feedbackId ID of the feedback to retrieve
     * @return ResponseEntity containing the requested feedback or error response
     */
    @GetMapping("/{feedbackId}")
    public ResponseEntity<ApiResponse<FeedbackModel>> getFeedbackById(
            @PathVariable String feedbackId) {
        try {
            log.info("Fetching feedback with ID: {}", feedbackId);
            ResponseEntity<ApiResponse<FeedbackModel>> response = feedbackService.getFeedbackById(feedbackId);
            log.info("Successfully retrieved feedback with ID: {}", feedbackId);
            return response;
        } catch (Exception e) {
            log.error("Error fetching feedback with ID {}: {}", feedbackId, e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(new ApiResponse<>("Failed to fetch feedback: " + e.getMessage(), null));
        }
    }

    /**
     * Delete a specific feedback by its ID. Only accessible by HOD.
     *
     * @param feedbackId ID of the feedback to delete
     * @param request HTTP request containing user information
     * @return ResponseEntity indicating deletion status
     */
    @DeleteMapping("/delete/{feedbackId}")
    public ResponseEntity<ApiResponse<Void>> deleteFeedback(
            @PathVariable String feedbackId,
            HttpServletRequest request) {
        try {
            log.info("Attempting to delete feedback with ID: {}", feedbackId);
            ResponseEntity<ApiResponse<Void>> response = feedbackService.deleteFeedbackById(feedbackId, request);
            log.info("Successfully processed deletion request for feedback ID: {}", feedbackId);
            return response;
        } catch (Exception e) {
            log.error("Error deleting feedback with ID {}: {}", feedbackId, e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(new ApiResponse<>("Failed to delete feedback: " + e.getMessage(), null));
        }
    }

    /**
     * Update an existing feedback.
     *
     * @param feedbackId ID of the feedback to update
     * @param feedbackModel Updated feedback data
     * @return ResponseEntity containing the updated feedback or error response
     */
    @PutMapping("/update/{feedbackId}")
    public ResponseEntity<ApiResponse<FeedbackModel>> updateFeedback(
            @PathVariable String feedbackId,
            @RequestBody FeedbackModel feedbackModel) {
        try {
            log.info("Updating feedback with ID: {}", feedbackId);
            ResponseEntity<ApiResponse<FeedbackModel>> response = feedbackService.updateFeedbackById(feedbackId, feedbackModel);
            log.info("Successfully processed update request for feedback ID: {}", feedbackId);
            return response;
        } catch (Exception e) {
            log.error("Error updating feedback with ID {}: {}", feedbackId, e.getMessage(), e);
            return ResponseEntity.internalServerError()
                    .body(new ApiResponse<>("Failed to update feedback: " + e.getMessage(), null));
        }
    }
}