package com.healthcare.dto;

import java.time.LocalDateTime;

public class HealthTimelineDTO {

    public enum EventType {
        APPOINTMENT,
        MEDICAL_RECORD,
        MEDICATION_START,
        MEDICATION_END
    }

    public static class EventResponse {
        private EventType eventType;
        private LocalDateTime eventDateTime;
        private String title;
        private String description;
        private Long referenceId;

        public EventResponse() {
        }

        public EventResponse(EventType eventType, LocalDateTime eventDateTime, String title, String description, Long referenceId) {
            this.eventType = eventType;
            this.eventDateTime = eventDateTime;
            this.title = title;
            this.description = description;
            this.referenceId = referenceId;
        }

        public EventType getEventType() {
            return eventType;
        }

        public void setEventType(EventType eventType) {
            this.eventType = eventType;
        }

        public LocalDateTime getEventDateTime() {
            return eventDateTime;
        }

        public void setEventDateTime(LocalDateTime eventDateTime) {
            this.eventDateTime = eventDateTime;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public Long getReferenceId() {
            return referenceId;
        }

        public void setReferenceId(Long referenceId) {
            this.referenceId = referenceId;
        }
    }
}
