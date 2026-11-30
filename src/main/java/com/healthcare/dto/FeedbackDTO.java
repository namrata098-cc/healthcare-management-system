package com.healthcare.dto;

import com.healthcare.entity.Feedback;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class FeedbackDTO {

    public static class SubmitRequest {
        @NotNull(message = "User ID is required")
        private Long userId;

        @NotNull(message = "Doctor ID is required")
        private Long doctorId;

        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be at least 1")
        @Max(value = 5, message = "Rating must be at most 5")
        private Integer rating;

        @Size(max = 1000, message = "Comment must not exceed 1000 characters")
        private String comment;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public Long getDoctorId() { return doctorId; }
        public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }
        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
    }

    public static class UpdateRequest {
        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be at least 1")
        @Max(value = 5, message = "Rating must be at most 5")
        private Integer rating;

        @Size(max = 1000, message = "Comment must not exceed 1000 characters")
        private String comment;

        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
    }

    public static class Response {
        private Long id;
        private Long userId;
        private String userName;
        private Long doctorId;
        private String doctorName;
        private Integer rating;
        private String comment;
        private LocalDateTime createdAt;

        public static Response fromEntity(Feedback feedback) {
            if (feedback == null) return null;
            Response res = new Response();
            res.setId(feedback.getId());
            if (feedback.getUser() != null) {
                res.setUserId(feedback.getUser().getId());
                res.setUserName(feedback.getUser().getFullName());
            }
            if (feedback.getDoctor() != null) {
                res.setDoctorId(feedback.getDoctor().getId());
                if (feedback.getDoctor().getUser() != null) {
                    res.setDoctorName(feedback.getDoctor().getUser().getFullName());
                }
            }
            res.setRating(feedback.getRating());
            res.setComment(feedback.getComment());
            res.setCreatedAt(feedback.getCreatedAt());
            return res;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getUserName() { return userName; }
        public void setUserName(String userName) { this.userName = userName; }
        public Long getDoctorId() { return doctorId; }
        public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }
        public String getDoctorName() { return doctorName; }
        public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
