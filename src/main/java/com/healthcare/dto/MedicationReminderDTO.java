package com.healthcare.dto;

import com.healthcare.entity.MedicationReminder;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class MedicationReminderDTO {

    public static class CreateRequest {
        @NotBlank(message = "Medication name is required")
        @Size(max = 100, message = "Medication name must not exceed 100 characters")
        private String medicationName;

        @NotBlank(message = "Dosage is required")
        @Size(max = 100, message = "Dosage must not exceed 100 characters")
        private String dosage;

        @NotBlank(message = "Schedule is required")
        @Size(max = 100, message = "Schedule must not exceed 100 characters")
        private String schedule;

        @NotNull(message = "Start date is required")
        private LocalDate startDate;

        private LocalDate endDate;

        @Size(max = 500, message = "Instructions must not exceed 500 characters")
        private String instructions;

        public String getMedicationName() { return medicationName; }
        public void setMedicationName(String medicationName) { this.medicationName = medicationName; }
        public String getDosage() { return dosage; }
        public void setDosage(String dosage) { this.dosage = dosage; }
        public String getSchedule() { return schedule; }
        public void setSchedule(String schedule) { this.schedule = schedule; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public String getInstructions() { return instructions; }
        public void setInstructions(String instructions) { this.instructions = instructions; }
    }

    public static class UpdateRequest {
        @Size(max = 100, message = "Dosage must not exceed 100 characters")
        private String dosage;

        @Size(max = 100, message = "Schedule must not exceed 100 characters")
        private String schedule;

        private LocalDate endDate;
        private Boolean active;

        @Size(max = 500, message = "Instructions must not exceed 500 characters")
        private String instructions;

        public String getDosage() { return dosage; }
        public void setDosage(String dosage) { this.dosage = dosage; }
        public String getSchedule() { return schedule; }
        public void setSchedule(String schedule) { this.schedule = schedule; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public Boolean getActive() { return active; }
        public void setActive(Boolean active) { this.active = active; }
        public String getInstructions() { return instructions; }
        public void setInstructions(String instructions) { this.instructions = instructions; }
    }

    public static class Response {
        private Long id;
        private Long patientId;
        private String patientName;
        private String medicationName;
        private String dosage;
        private String schedule;
        private LocalDate startDate;
        private LocalDate endDate;
        private boolean active;
        private String instructions;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public static Response fromEntity(MedicationReminder reminder) {
            if (reminder == null) return null;
            Response res = new Response();
            res.setId(reminder.getId());
            if (reminder.getPatient() != null) {
                res.setPatientId(reminder.getPatient().getId());
                if (reminder.getPatient().getUser() != null) {
                    res.setPatientName(reminder.getPatient().getUser().getFullName());
                }
            }
            res.setMedicationName(reminder.getMedicationName());
            res.setDosage(reminder.getDosage());
            res.setSchedule(reminder.getSchedule());
            res.setStartDate(reminder.getStartDate());
            res.setEndDate(reminder.getEndDate());
            res.setActive(reminder.isActive());
            res.setInstructions(reminder.getInstructions());
            res.setCreatedAt(reminder.getCreatedAt());
            res.setUpdatedAt(reminder.getUpdatedAt());
            return res;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getPatientId() { return patientId; }
        public void setPatientId(Long patientId) { this.patientId = patientId; }
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        public String getMedicationName() { return medicationName; }
        public void setMedicationName(String medicationName) { this.medicationName = medicationName; }
        public String getDosage() { return dosage; }
        public void setDosage(String dosage) { this.dosage = dosage; }
        public String getSchedule() { return schedule; }
        public void setSchedule(String schedule) { this.schedule = schedule; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public boolean isActive() { return active; }
        public void setActive(boolean active) { this.active = active; }
        public String getInstructions() { return instructions; }
        public void setInstructions(String instructions) { this.instructions = instructions; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }
}
