package com.healthcare.dto;

import com.healthcare.entity.MedicalRecord;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class MedicalRecordDTO {

    public static class CreateRequest {
        @NotNull(message = "Patient ID is required")
        private Long patientId;

        @NotNull(message = "Doctor ID is required")
        private Long doctorId;

        private Long appointmentId;

        @NotBlank(message = "Diagnosis is required")
        @Size(max = 1000, message = "Diagnosis must not exceed 1000 characters")
        private String diagnosis;

        @Size(max = 1000, message = "Prescription must not exceed 1000 characters")
        private String prescription;

        @Size(max = 1000, message = "Lab results notes must not exceed 1000 characters")
        private String labResults;

        @Size(max = 1000, message = "Follow-up notes must not exceed 1000 characters")
        private String followUpNotes;

        public Long getPatientId() { return patientId; }
        public void setPatientId(Long patientId) { this.patientId = patientId; }
        public Long getDoctorId() { return doctorId; }
        public void setDoctorId(Long doctorId) { this.doctorId = doctorId; }
        public Long getAppointmentId() { return appointmentId; }
        public void setAppointmentId(Long appointmentId) { this.appointmentId = appointmentId; }
        public String getDiagnosis() { return diagnosis; }
        public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
        public String getPrescription() { return prescription; }
        public void setPrescription(String prescription) { this.prescription = prescription; }
        public String getLabResults() { return labResults; }
        public void setLabResults(String labResults) { this.labResults = labResults; }
        public String getFollowUpNotes() { return followUpNotes; }
        public void setFollowUpNotes(String followUpNotes) { this.followUpNotes = followUpNotes; }
    }

    public static class UpdateRequest {
        @Size(max = 1000, message = "Diagnosis must not exceed 1000 characters")
        private String diagnosis;

        @Size(max = 1000, message = "Prescription must not exceed 1000 characters")
        private String prescription;

        @Size(max = 1000, message = "Lab results notes must not exceed 1000 characters")
        private String labResults;

        @Size(max = 1000, message = "Follow-up notes must not exceed 1000 characters")
        private String followUpNotes;

        public String getDiagnosis() { return diagnosis; }
        public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
        public String getPrescription() { return prescription; }
        public void setPrescription(String prescription) { this.prescription = prescription; }
        public String getLabResults() { return labResults; }
        public void setLabResults(String labResults) { this.labResults = labResults; }
        public String getFollowUpNotes() { return followUpNotes; }
        public void setFollowUpNotes(String followUpNotes) { this.followUpNotes = followUpNotes; }
    }

    public static class Response {
        private Long id;
        private Long patientId;
        private String patientName;
        private Long doctorId;
        private String doctorName;
        private Long appointmentId;
        private String diagnosis;
        private String prescription;
        private String labResults;
        private String followUpNotes;
        private LocalDateTime recordDate;

        public static Response fromEntity(MedicalRecord record) {
            if (record == null) return null;
            Response res = new Response();
            res.setId(record.getId());
            if (record.getPatient() != null) {
                res.setPatientId(record.getPatient().getId());
                if (record.getPatient().getUser() != null) {
                    res.setPatientName(record.getPatient().getUser().getFullName());
                }
            }
            if (record.getDoctor() != null) {
                res.setDoctorId(record.getDoctor().getId());
                if (record.getDoctor().getUser() != null) {
                    res.setDoctorName(record.getDoctor().getUser().getFullName());
                }
            }
            if (record.getAppointment() != null) {
                res.setAppointmentId(record.getAppointment().getId());
            }
            res.setDiagnosis(record.getDiagnosis());
            res.setPrescription(record.getPrescription());
            res.setLabResults(record.getLabResults());
            res.setFollowUpNotes(record.getFollowUpNotes());
            res.setRecordDate(record.getRecordDate());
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
        public Long getAppointmentId() { return appointmentId; }
        public void setAppointmentId(Long appointmentId) { this.appointmentId = appointmentId; }
        public String getDiagnosis() { return diagnosis; }
        public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
        public String getPrescription() { return prescription; }
        public void setPrescription(String prescription) { this.prescription = prescription; }
        public String getLabResults() { return labResults; }
        public void setLabResults(String labResults) { this.labResults = labResults; }
        public String getFollowUpNotes() { return followUpNotes; }
        public void setFollowUpNotes(String followUpNotes) { this.followUpNotes = followUpNotes; }
        public LocalDateTime getRecordDate() { return recordDate; }
        public void setRecordDate(LocalDateTime recordDate) { this.recordDate = recordDate; }
    }
}
