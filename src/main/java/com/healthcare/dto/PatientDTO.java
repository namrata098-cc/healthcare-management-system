package com.healthcare.dto;

import com.healthcare.entity.Patient;
import com.healthcare.entity.Patient.Gender;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class PatientDTO {

    public static class CreateRequest {
        @Past(message = "Date of birth must be in the past")
        private LocalDate dateOfBirth;

        private Gender gender;

        @Size(max = 255, message = "Address must not exceed 255 characters")
        private String address;

        @Size(max = 500, message = "Medical history summary must not exceed 500 characters")
        private String medicalHistory;

        @Size(max = 200, message = "Allergies description must not exceed 200 characters")
        private String allergies;

        public LocalDate getDateOfBirth() { return dateOfBirth; }
        public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
        public Gender getGender() { return gender; }
        public void setGender(Gender gender) { this.gender = gender; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public String getMedicalHistory() { return medicalHistory; }
        public void setMedicalHistory(String medicalHistory) { this.medicalHistory = medicalHistory; }
        public String getAllergies() { return allergies; }
        public void setAllergies(String allergies) { this.allergies = allergies; }
    }

    public static class UpdateRequest {
        @Size(max = 255, message = "Address must not exceed 255 characters")
        private String address;

        @Size(max = 500, message = "Medical history summary must not exceed 500 characters")
        private String medicalHistory;

        @Size(max = 200, message = "Allergies description must not exceed 200 characters")
        private String allergies;

        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public String getMedicalHistory() { return medicalHistory; }
        public void setMedicalHistory(String medicalHistory) { this.medicalHistory = medicalHistory; }
        public String getAllergies() { return allergies; }
        public void setAllergies(String allergies) { this.allergies = allergies; }
    }

    public static class Response {
        private Long id;
        private Long userId;
        private String userFullName;
        private String userEmail;
        private String userPhoneNumber;
        private LocalDate dateOfBirth;
        private Gender gender;
        private String address;
        private String medicalHistory;
        private String allergies;

        public static Response fromEntity(Patient patient) {
            if (patient == null) return null;
            Response res = new Response();
            res.setId(patient.getId());
            if (patient.getUser() != null) {
                res.setUserId(patient.getUser().getId());
                res.setUserFullName(patient.getUser().getFullName());
                res.setUserEmail(patient.getUser().getEmail());
                res.setUserPhoneNumber(patient.getUser().getPhoneNumber());
            }
            res.setDateOfBirth(patient.getDateOfBirth());
            res.setGender(patient.getGender());
            res.setAddress(patient.getAddress());
            res.setMedicalHistory(patient.getMedicalHistory());
            res.setAllergies(patient.getAllergies());
            return res;
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getUserFullName() { return userFullName; }
        public void setUserFullName(String userFullName) { this.userFullName = userFullName; }
        public String getUserEmail() { return userEmail; }
        public void setUserEmail(String userEmail) { this.userEmail = userEmail; }
        public String getUserPhoneNumber() { return userPhoneNumber; }
        public void setUserPhoneNumber(String userPhoneNumber) { this.userPhoneNumber = userPhoneNumber; }
        public LocalDate getDateOfBirth() { return dateOfBirth; }
        public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
        public Gender getGender() { return gender; }
        public void setGender(Gender gender) { this.gender = gender; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public String getMedicalHistory() { return medicalHistory; }
        public void setMedicalHistory(String medicalHistory) { this.medicalHistory = medicalHistory; }
        public String getAllergies() { return allergies; }
        public void setAllergies(String allergies) { this.allergies = allergies; }
    }
}
