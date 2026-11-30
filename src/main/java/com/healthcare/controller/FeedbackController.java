package com.healthcare.controller;

import com.healthcare.dto.FeedbackDTO;
import com.healthcare.entity.Feedback;
import com.healthcare.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or @securityService.isCurrentUser(#request.userId, authentication)")
    public ResponseEntity<FeedbackDTO.Response> submitFeedback(
            @Valid @RequestBody FeedbackDTO.SubmitRequest request) {

        Feedback feedback = feedbackService.submitFeedback(
                request.getUserId(),
                request.getDoctorId(),
                request.getRating(),
                request.getComment()
        );

        return new ResponseEntity<>(FeedbackDTO.Response.fromEntity(feedback), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<FeedbackDTO.Response> getFeedbackById(@PathVariable Long id) {
        return feedbackService.findById(id)
                .map(FeedbackDTO.Response::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/doctor/{doctorId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<FeedbackDTO.Response>> getDoctorFeedback(
            @PathVariable Long doctorId,
            @RequestParam(required = false) Integer rating) {

        List<Feedback> feedbacks;
        if (rating != null) {
            feedbacks = feedbackService.findByDoctorAndRating(doctorId, rating);
        } else {
            feedbacks = feedbackService.findByDoctor(doctorId);
        }

        return ResponseEntity.ok(feedbacks.stream().map(FeedbackDTO.Response::fromEntity).toList());
    }

    @GetMapping("/doctor/{doctorId}/average")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Double> getAverageRating(
            @PathVariable Long doctorId) {

        return ResponseEntity.ok(
                feedbackService.getAverageRating(doctorId)
        );
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isCurrentUser(#userId, authentication)")
    public ResponseEntity<List<FeedbackDTO.Response>> getUserFeedback(
            @PathVariable Long userId) {

        List<Feedback> feedbacks = feedbackService.findByUser(userId);
        return ResponseEntity.ok(feedbacks.stream().map(FeedbackDTO.Response::fromEntity).toList());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isFeedbackOwner(#id, authentication)")
    public ResponseEntity<FeedbackDTO.Response> updateFeedback(
            @PathVariable Long id,
            @Valid @RequestBody FeedbackDTO.UpdateRequest request) {

        Feedback updatedFeedback = feedbackService.updateFeedback(
                id,
                request.getRating(),
                request.getComment()
        );

        return ResponseEntity.ok(FeedbackDTO.Response.fromEntity(updatedFeedback));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteFeedback(@PathVariable Long id) {
        feedbackService.deleteFeedback(id);
        return ResponseEntity.noContent().build();
    }

    // Retained for backward compatibility
    public static class SubmitFeedbackRequest extends FeedbackDTO.SubmitRequest {
    }

    public static class UpdateFeedbackRequest extends FeedbackDTO.UpdateRequest {
    }
}

