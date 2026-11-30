package com.healthcare.dto;

import com.healthcare.entity.Appointment;
import com.healthcare.entity.Appointment.Status;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class AppointmentDTO {

    public static class BookRequest {
        @NotNull(message = "Patient ID is required")
        private Long patientId;

        @NotNull(message = "Doctor ID is required")
        private Long doctorId;

        @NotNull(message = "Appointment date and time are required")
        @FutureOrPresent(message = "Appointment must be scheduled for today or a future date")
        private LocalDateTime appointmentDateTime;

        @Size(max = 500, message = "Reason must not exceed 500 characters")
        private String reason;

        private Boolean followUp;

        public Long getPatientId() { return patientId; }
        public void setPatientId(Long patientId) { this.patientId = patientId; }
        public Long getDoctorId() { return doctorId; }
        public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }
        public LocalDateTime getAppointmentDateTime() { return appointmentDateTime; }
        public void setAppointmentDateTime(LocalDateTime appointmentDateTime) { this.appointmentDateTime = appointmentDateTime; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public Boolean getFollowUp() { return followUp; }
        public void setFollowUp(Boolean followUp) { this.followUp = followUp; }
    }

    public static class RescheduleRequest {
        @NotNull(message = "New appointment date and time are required")
        @FutureOrPresent(message = "New appointment must be scheduled for today or a future date")
        private LocalDateTime newDateTime;

        @Size(max = 1000, message = "Notes must not exceed 1000 characters")
        private String notes;

        public LocalDateTime getNewDateTime() { return newDateTime; }
        public void setNewDateTime(LocalDateTime newDateTime) { this.newDateTime = newDateTime; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class Response {
        private Long id;
        private Long patientId;
        private String patientName;
        private Long doctorId;
        private String doctorName;
        private LocalDateTime appointmentDateTime;
        private Status status;
        private String reason;
        private String notes;
        private boolean followUp;
        private LocalDateTime createdAt;

        public static Response fromEntity(Appointment appointment) {
            if (appointment == null) return null;
            Response res = new Response();
            res.setId(appointment.getId());
            if (appointment.getPatient() != null) {
                res.setPatientId(appointment.getPatient().getId());
                if (appointment.getPatient().getUser() != null) {
                    res.setPatientName(appointment.getPatient().getUser().getFullName());
                }
            }
            if (appointment.getDoctor() != null) {
                res.setDoctorId(appointment.getDoctor().getId());
                if (appointment.getDoctor().getUser() != null) {
                    res.setDoctorName(appointment.getDoctor().getUser().getFullName());
                }
            }
            res.setAppointmentDateTime(appointment.getAppointmentDateTime());
            res.setStatus(appointment.getStatus());
            res.setReason(appointment.getReason());
            res.setNotes(appointment.getNotes());
            res.setFollowUp(appointment.isFollowUp());
            res.setCreatedAt(appointment.getCreatedAt());
            return res;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getPatientId() { return patientId; }
        public void setPatientId(Long patientId) { this.patientId = patientId; }
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        public Long getDoctorId() { return doctorId; }
        public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }
        public String getDoctorName() { return doctorName; }
        public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
        public LocalDateTime getAppointmentDateTime() { return appointmentDateTime; }
        public void setAppointmentDateTime(LocalDateTime appointmentDateTime) { this.appointmentDateTime = appointmentDateTime; }
        public Status getStatus() { return status; }
        public void setStatus(Status status) { this.status = status; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public boolean isFollowUp() { return followUp; }
        public void setFollowUp(boolean followUp) { this.followUp = followUp; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
