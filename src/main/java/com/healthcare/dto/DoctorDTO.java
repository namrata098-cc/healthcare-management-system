package com.healthcare.dto;

import com.healthcare.entity.Doctor;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class DoctorDTO {

    public static class RegisterRequest {
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        private String password;

        private String phoneNumber;

        @NotBlank(message = "Specialization is required")
        @Size(max = 100, message = "Specialization must not exceed 100 characters")
        private String specialization;

        @NotBlank(message = "Qualification is required")
        @Size(max = 150, message = "Qualification must not exceed 150 characters")
        private String qualification;

        private Integer experienceYears;

        @Positive(message = "Consultation fee must be positive")
        private Double consultationFee;

        private boolean available = true;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getPhoneNumber() { return phoneNumber; }
        public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
        public String getSpecialization() { return specialization; }
        public void setSpecialization(String specialization) { this.specialization = specialization; }
        public String getQualification() { return qualification; }
        public void setQualification(String qualification) { this.qualification = qualification; }
        public Integer getExperienceYears() { return experienceYears; }
        public void setExperienceYears(Integer experienceYears) { this.experienceYears = experienceYears; }
        public Double getConsultationFee() { return consultationFee; }
        public void setConsultationFee(Double consultationFee) { this.consultationFee = consultationFee; }
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
    }

    public static class CreateRequest {
        @NotBlank(message = "Specialization is required")
        @Size(max = 100, message = "Specialization must not exceed 100 characters")
        private String specialization;

        @NotBlank(message = "Qualification is required")
        @Size(max = 150, message = "Qualification must not exceed 150 characters")
        private String qualification;

        private Integer experienceYears;

        @Positive(message = "Consultation fee must be positive")
        private Double consultationFee;

        private boolean available = true;

        public String getSpecialization() { return specialization; }
        public void setSpecialization(String specialization) { this.specialization = specialization; }
        public String getQualification() { return qualification; }
        public void setQualification(String qualification) { this.qualification = qualification; }
        public Integer getExperienceYears() { return experienceYears; }
        public void setExperienceYears(Integer experienceYears) { this.experienceYears = experienceYears; }
        public Double getConsultationFee() { return consultationFee; }
        public void setConsultationFee(Double consultationFee) { this.consultationFee = consultationFee; }
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
    }

    public static class UpdateRequest {
        @NotBlank(message = "Specialization is required")
        @Size(max = 100, message = "Specialization must not exceed 100 characters")
        private String specialization;

        @NotBlank(message = "Qualification is required")
        @Size(max = 150, message = "Qualification must not exceed 150 characters")
        private String qualification;

        private Integer experienceYears;

        @Positive(message = "Consultation fee must be positive")
        private Double consultationFee;

        public String getSpecialization() { return specialization; }
        public void setSpecialization(String specialization) { this.specialization = specialization; }
        public String getQualification() { return qualification; }
        public void setQualification(String qualification) { this.qualification = qualification; }
        public Integer getExperienceYears() { return experienceYears; }
        public void setExperienceYears(Integer experienceYears) { this.experienceYears = experienceYears; }
        public Double getConsultationFee() { return consultationFee; }
        public void setConsultationFee(Double consultationFee) { this.consultationFee = consultationFee; }
    }

    public static class Response {
        private Long id;
        private Long userId;
        private String userFullName;
        private String userEmail;
        private String userPhoneNumber;
        private String specialization;
        private String qualification;
        private Integer experienceYears;
        private Double consultationFee;
        private boolean available;

        public static Response fromEntity(Doctor doctor) {
            if (doctor == null) return null;
            Response res = new Response();
            res.setId(doctor.getId());
            if (doctor.getUser() != null) {
                res.setUserId(doctor.getUser().getId());
                res.setUserFullName(doctor.getUser().getFullName());
                res.setUserEmail(doctor.getUser().getEmail());
                res.setUserPhoneNumber(doctor.getUser().getPhoneNumber());
            }
            res.setSpecialization(doctor.getSpecialization());
            res.setQualification(doctor.getQualification());
            res.setExperienceYears(doctor.getExperienceYears());
            res.setConsultationFee(doctor.getConsultationFee());
            res.setAvailable(doctor.isAvailable());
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
        public String getSpecialization() { return specialization; }
        public void setSpecialization(String specialization) { this.specialization = specialization; }
        public String getQualification() { return qualification; }
        public void setQualification(String qualification) { this.qualification = qualification; }
        public Integer getExperienceYears() { return experienceYears; }
        public void setExperienceYears(Integer experienceYears) { this.experienceYears = experienceYears; }
        public Double getConsultationFee() { return consultationFee; }
        public void setConsultationFee(Double consultationFee) { this.consultationFee = consultationFee; }
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
    }
}
