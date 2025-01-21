package com.analytics_insights_service.analytics_insights_service.service;

import com.analytics_insights_service.analytics_insights_service.dto.ApiResponse;
import com.analytics_insights_service.analytics_insights_service.dto.FeedbackDto;
import com.analytics_insights_service.analytics_insights_service.model.FeedbackModel;
import com.analytics_insights_service.analytics_insights_service.repository.FeedbackRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import userService.getUserInfoResponse;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Service
public class FeedbackService {
    private static final Logger log = LoggerFactory.getLogger(FeedbackService.class);
    private final FeedbackRepository feedbackRepository;
    private final UserClientService userClientService;

    @Autowired
    public FeedbackService(FeedbackRepository feedbackRepository, UserClientService userClientService) {
        this.feedbackRepository = feedbackRepository;
        this.userClientService = userClientService;
    }

    private getUserInfoResponse fetchUserInfo(String userId) {
        return userClientService.getUserInfo(userId);
    }

    @KafkaListener(
            topics = "sop-created",
            groupId = "analytics-insights-service"
    )
    public void FeedbackCreatedListener(String data) throws JsonProcessingException {
        log.info("Received SOP created event: {}", data);
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            FeedbackDto feedbackDto = objectMapper.readValue(data, FeedbackDto.class);

            FeedbackModel feedbackModel = new FeedbackModel();
            feedbackModel.setId(new ObjectId().toString());
            feedbackModel.setSopId(feedbackDto.getId());
            feedbackModel.setTitle(feedbackDto.getTitle());
            feedbackModel.setTimestamp(new Date());

            FeedbackModel savedModel = feedbackRepository.save(feedbackModel);

            // Verify the save was successful
            Optional<FeedbackModel> verifiedSave = feedbackRepository.findById(savedModel.getId());
            if (!verifiedSave.isPresent()) {
                log.error("Failed to verify saved feedback with id: {}", savedModel.getId());
                throw new RuntimeException("Failed to verify feedback save");
            }

            log.info("Saved and verified Feedback model with timestamp: {}", feedbackModel.getTimestamp());
        } catch (Exception e) {
            log.error("Error processing SOP created event: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public ResponseEntity<ApiResponse<List<FeedbackModel>>> getFeedbacksBySopId(String sopId) throws InterruptedException {
        log.info("Fetching feedbacks for sopId: {}", sopId);
        int maxRetries = 3;
        int retryDelayMs = 1000;

        for (int i = 0; i < maxRetries; i++) {
            try {
                List<FeedbackModel> feedbacks = feedbackRepository.findBySopId(sopId);

                // Fix any feedbacks with incorrect timestamps
                boolean needsUpdate = false;
                for (FeedbackModel feedback : feedbacks) {
                    if (feedback.getTimestamp() == null ||
                            feedback.getTimestamp().getYear() + 1900 <= 1970) {
                        feedback.setTimestamp(new Date());
                        needsUpdate = true;
                    }
                }

                if (needsUpdate) {
                    feedbacks = feedbackRepository.saveAll(feedbacks);
                }

                if (!feedbacks.isEmpty()) {
                    log.info("Found {} feedbacks for sopId: {}", feedbacks.size(), sopId);
                    ApiResponse<List<FeedbackModel>> response = new ApiResponse<>("Feedbacks retrieved successfully", feedbacks);
                    return new ResponseEntity<>(response, HttpStatus.OK);
                }

                if (i < maxRetries - 1) {
                    log.info("No feedbacks found for sopId: {}. Retry attempt {}/{}", sopId, i + 1, maxRetries);
                    Thread.sleep(retryDelayMs);
                }

            } catch (Exception e) {
                log.error("Error on retry {} fetching feedbacks: ", i + 1, e);
                if (i == maxRetries - 1) {
                    throw e;
                }
            }
        }

        ApiResponse<List<FeedbackModel>> response = new ApiResponse<>("No feedbacks found for the given SOP ID", null);
        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    @Transactional
    public ResponseEntity<ApiResponse<FeedbackModel>> createFeedback(String sopId, FeedbackModel feedbackModel, HttpServletRequest request) {
        String userId = request.getHeader("X-User-Id");
        String userRole = request.getHeader("X-User-Role");
        String departmentId = request.getHeader("X-Department-Id");
        log.info("Creating feedback for sopId: {} with departmentId: {}", sopId, departmentId);

        if (userId == null || userId.isEmpty()) {
            ApiResponse<FeedbackModel> response = new ApiResponse<>("User ID header is missing", null);
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }

        if ("HOD".equalsIgnoreCase(userRole)) {
            ApiResponse<FeedbackModel> response = new ApiResponse<>("HoD cannot add feedback", null);
            return new ResponseEntity<>(response, HttpStatus.FORBIDDEN);
        }

        try {
            boolean sopExists = feedbackRepository.existsBySopId(sopId);
            if (sopExists) {
                getUserInfoResponse userInfoResponse = fetchUserInfo(userId);
                log.info("User Info Response: {}", userInfoResponse);
                String userName = userInfoResponse.getName();
                String profilePic = userInfoResponse.getProfilePictureUrl();
                String departmentName = userInfoResponse.getDepartmentName();

                List<FeedbackModel> existingFeedbacks = feedbackRepository.findBySopId(sopId);

                boolean userFeedbackExists = existingFeedbacks.stream()
                        .anyMatch(feedback -> userName != null && userName.equals(feedback.getUserName()));

                if (userFeedbackExists) {
                    ApiResponse<FeedbackModel> response = new ApiResponse<>("You cannot add feedback twice on this SOP. Please update your existing feedback.", null);
                    return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
                }

                FeedbackModel newFeedback = new FeedbackModel();
                newFeedback.setSopId(sopId);
                newFeedback.setTitle(!existingFeedbacks.isEmpty() ? existingFeedbacks.get(0).getTitle() : feedbackModel.getTitle());
                newFeedback.setUserName(userName);
                newFeedback.setRole(userRole);
                newFeedback.setProfilePic(profilePic);
                newFeedback.setDepartmentName(departmentName);
                newFeedback.setContent(feedbackModel.getContent());
                newFeedback.setTimestamp(new Date());

                FeedbackModel savedFeedback = feedbackRepository.save(newFeedback);
                log.info("Successfully created feedback with id: {}", savedFeedback.getId());

                deleteNullFeedbacks(sopId);

                ApiResponse<FeedbackModel> response = new ApiResponse<>("New feedback created successfully", savedFeedback);
                return new ResponseEntity<>(response, HttpStatus.CREATED);
            }

            ApiResponse<FeedbackModel> response = new ApiResponse<>("SOP ID does not exist", null);
            return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("Error creating feedback: ", e);
            ApiResponse<FeedbackModel> response = new ApiResponse<>("Failed to create feedback: " + e.getMessage(), null);
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional
    public ResponseEntity<ApiResponse<FeedbackModel>> getFeedbackById(String feedbackId) {
        log.info("Fetching feedback with id: {}", feedbackId);
        try {
            Optional<FeedbackModel> feedbackOpt = feedbackRepository.findById(feedbackId);

            if (feedbackOpt.isPresent()) {
                FeedbackModel feedback = feedbackOpt.get();
                validateAndFixTimestamp(feedback);
                feedback = feedbackRepository.save(feedback);

                log.info("Successfully retrieved feedback with id: {}", feedbackId);
                ApiResponse<FeedbackModel> response = new ApiResponse<>("Feedback retrieved successfully", feedback);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }

            ApiResponse<FeedbackModel> response = new ApiResponse<>("Feedback not found with ID: " + feedbackId, null);
            return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("Error retrieving feedback: ", e);
            ApiResponse<FeedbackModel> response = new ApiResponse<>("Failed to retrieve feedback: " + e.getMessage(), null);
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional
    public ResponseEntity<ApiResponse<FeedbackModel>> addResponse(String feedbackId, String response, HttpServletRequest request) {
        log.info("Adding response to feedback with id: {}", feedbackId);
        try {
            String userRole = request.getHeader("X-User-Role");

            if (!"HOD".equalsIgnoreCase(userRole)) {
                ApiResponse<FeedbackModel> apiResponse = new ApiResponse<>("Only HOD can add a response to this feedback", null);
                return new ResponseEntity<>(apiResponse, HttpStatus.FORBIDDEN);
            }

            Optional<FeedbackModel> feedbackOpt = feedbackRepository.findById(feedbackId);

            if (feedbackOpt.isPresent()) {
                FeedbackModel feedback = feedbackOpt.get();
                feedback.setResponse(response);
                validateAndFixTimestamp(feedback);

                FeedbackModel updatedFeedback = feedbackRepository.save(feedback);
                log.info("Successfully added response to feedback with id: {}", feedbackId);

                ApiResponse<FeedbackModel> apiResponse = new ApiResponse<>("Response added successfully", updatedFeedback);
                return new ResponseEntity<>(apiResponse, HttpStatus.OK);
            }

            ApiResponse<FeedbackModel> apiResponse = new ApiResponse<>("Feedback not found with ID: " + feedbackId, null);
            return new ResponseEntity<>(apiResponse, HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("Error adding response to feedback: ", e);
            ApiResponse<FeedbackModel> apiResponse = new ApiResponse<>("Failed to add response: " + e.getMessage(), null);
            return new ResponseEntity<>(apiResponse, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional
    public ResponseEntity<ApiResponse<Void>> deleteFeedbackById(String feedbackId, HttpServletRequest request) {
        log.info("Attempting to delete feedback with id: {}", feedbackId);
        try {
            String userRole = request.getHeader("X-User-Role");
            log.info("User role: {}", userRole);

            if (!"HOD".equalsIgnoreCase(userRole)) {
                ApiResponse<Void> apiResponse = new ApiResponse<>("Only HOD can delete this feedback", null);
                return new ResponseEntity<>(apiResponse, HttpStatus.FORBIDDEN);
            }

            Optional<FeedbackModel> feedbackOpt = feedbackRepository.findById(feedbackId);

            if (feedbackOpt.isPresent()) {
                feedbackRepository.delete(feedbackOpt.get());
                log.info("Successfully deleted feedback with id: {}", feedbackId);

                ApiResponse<Void> response = new ApiResponse<>("Feedback deleted successfully", null);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }

            ApiResponse<Void> response = new ApiResponse<>("Feedback with ID " + feedbackId + " does not exist", null);
            return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("Error deleting feedback: ", e);
            ApiResponse<Void> response = new ApiResponse<>("Failed to delete feedback: " + e.getMessage(), null);
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Transactional
    public ResponseEntity<ApiResponse<FeedbackModel>> updateFeedbackById(String feedbackId, FeedbackModel feedbackModel) {
        log.info("Updating feedback with ID: {}", feedbackId);
        log.info("Incoming feedback content: {}", feedbackModel.getContent());

        try {
            Optional<FeedbackModel> existingFeedbackOpt = feedbackRepository.findById(feedbackId);

            if (existingFeedbackOpt.isPresent()) {
                FeedbackModel existingFeedback = existingFeedbackOpt.get();
                existingFeedback.setContent(feedbackModel.getContent());
                existingFeedback.setTimestamp(new Date());  // Update timestamp on modification

                FeedbackModel updatedFeedback = feedbackRepository.save(existingFeedback);
                log.info("Successfully updated feedback with id: {}", feedbackId);

                ApiResponse<FeedbackModel> response = new ApiResponse<>("Feedback updated successfully", updatedFeedback);
                return new ResponseEntity<>(response, HttpStatus.OK);
            }

            ApiResponse<FeedbackModel> response = new ApiResponse<>("Feedback with ID " + feedbackId + " does not exist", null);
            return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("Error updating feedback: ", e);
            ApiResponse<FeedbackModel> response = new ApiResponse<>("Failed to update feedback: " + e.getMessage(), null);
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Delete feedbacks with null content
     */
    private void deleteNullFeedbacks(String sopId) {
        log.info("Checking for null feedbacks for sopId: {}", sopId);
        try {
            List<FeedbackModel> feedbacks = feedbackRepository.findBySopId(sopId);
            int deletedCount = 0;

            for (FeedbackModel feedback : feedbacks) {
                if (feedback.getContent() == null || feedback.getContent().isEmpty()) {
                    feedbackRepository.delete(feedback);
                    deletedCount++;
                }
            }

            if (deletedCount > 0) {
                log.info("Deleted {} null feedbacks for sopId: {}", deletedCount, sopId);
            }
        } catch (Exception e) {
            log.error("Error while deleting null feedbacks for sopId {}: {}", sopId, e.getMessage());
        }
    }

    /**
     * Utility method to validate and fix timestamp if needed
     */
    private void validateAndFixTimestamp(FeedbackModel feedback) {
        if (feedback.getTimestamp() == null ||
                feedback.getTimestamp().getYear() + 1900 <= 1970) {
            feedback.setTimestamp(new Date());
            log.info("Fixed invalid timestamp for feedback id: {}", feedback.getId());
        }
    }

    /**
     * Batch update timestamps for all feedbacks in a given SOP
     */
    @Transactional
    public void updateAllTimestampsForSop(String sopId) {
        log.info("Batch updating timestamps for sopId: {}", sopId);
        try {
            List<FeedbackModel> feedbacks = feedbackRepository.findBySopId(sopId);
            boolean needsUpdate = false;

            for (FeedbackModel feedback : feedbacks) {
                if (feedback.getTimestamp() == null ||
                        feedback.getTimestamp().getYear() + 1900 <= 1970) {
                    feedback.setTimestamp(new Date());
                    needsUpdate = true;
                }
            }

            if (needsUpdate) {
                feedbackRepository.saveAll(feedbacks);
                log.info("Successfully updated timestamps for sopId: {}", sopId);
            }
        } catch (Exception e) {
            log.error("Error updating timestamps for sopId {}: {}", sopId, e.getMessage());
            throw new RuntimeException("Failed to update timestamps", e);
        }
    }
}