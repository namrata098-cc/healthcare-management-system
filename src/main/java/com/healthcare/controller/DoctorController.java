package com.healthcare.controller;

import com.healthcare.dto.DoctorDTO;
import com.healthcare.entity.Doctor;
import com.healthcare.service.DoctorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DoctorDTO.Response> registerDoctor(
            @Valid @RequestBody DoctorDTO.RegisterRequest request) {
        Doctor createdDoctor = doctorService.registerDoctor(request);
        return new ResponseEntity<>(DoctorDTO.Response.fromEntity(createdDoctor), HttpStatus.CREATED);
    }

    @PostMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DoctorDTO.Response> createDoctorProfile(
            @PathVariable Long userId,
            @Valid @RequestBody DoctorDTO.CreateRequest request) {

        Doctor doctor = new Doctor();
        doctor.setSpecialization(request.getSpecialization());
        doctor.setQualification(request.getQualification());
        doctor.setExperienceYears(request.getExperienceYears());
        doctor.setConsultationFee(request.getConsultationFee());
        doctor.setAvailable(request.isAvailable());

        Doctor createdDoctor = doctorService.createDoctorProfile(userId, doctor);
        return new ResponseEntity<>(DoctorDTO.Response.fromEntity(createdDoctor), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DoctorDTO.Response> getDoctorById(@PathVariable Long id) {
        return doctorService.findById(id)
                .map(DoctorDTO.Response::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DoctorDTO.Response> getDoctorByUserId(@PathVariable Long userId) {
        return doctorService.findByUserId(userId)
                .map(DoctorDTO.Response::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<DoctorDTO.Response>> getDoctors(
            @RequestParam(required = false) String specialization,
            @RequestParam(required = false) Boolean available) {

        List<Doctor> doctors;
        if (specialization != null && available != null && available) {
            doctors = doctorService.findAvailableBySpecialization(specialization);
        } else if (specialization != null) {
            doctors = doctorService.findBySpecialization(specialization);
        } else if (available != null && available) {
            doctors = doctorService.findAvailableDoctors();
        } else {
            doctors = doctorService.findAllDoctors();
        }

        return ResponseEntity.ok(doctors.stream().map(DoctorDTO.Response::fromEntity).toList());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isDoctorOwner(#id, authentication)")
    public ResponseEntity<DoctorDTO.Response> updateDoctorProfile(
            @PathVariable Long id,
            @Valid @RequestBody DoctorDTO.UpdateRequest request) {

        Doctor updatedDoctor = doctorService.updateDoctorProfile(
                id,
                request.getSpecialization(),
                request.getQualification(),
                request.getExperienceYears(),
                request.getConsultationFee()
        );

        return ResponseEntity.ok(DoctorDTO.Response.fromEntity(updatedDoctor));
    }

    @PutMapping("/{id}/availability")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isDoctorOwner(#id, authentication)")
    public ResponseEntity<DoctorDTO.Response> setAvailability(
            @PathVariable Long id,
            @RequestParam boolean available) {

        Doctor updatedDoctor = doctorService.setAvailability(id, available);
        return ResponseEntity.ok(DoctorDTO.Response.fromEntity(updatedDoctor));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteDoctorProfile(@PathVariable Long id) {
        doctorService.deleteDoctorProfile(id);
        return ResponseEntity.noContent().build();
    }

    // Retained for backward compatibility
    public static class UpdateDoctorRequest extends DoctorDTO.UpdateRequest {
    }
}

