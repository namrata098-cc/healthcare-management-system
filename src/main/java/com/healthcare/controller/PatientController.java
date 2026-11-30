package com.healthcare.controller;

import com.healthcare.dto.PatientDTO;
import com.healthcare.entity.Patient;
import com.healthcare.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isCurrentUser(#userId, authentication)")
    public ResponseEntity<PatientDTO.Response> createPatientProfile(
            @PathVariable Long userId,
            @Valid @RequestBody PatientDTO.CreateRequest request) {

        Patient patient = new Patient();
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setGender(request.getGender());
        patient.setAddress(request.getAddress());
        patient.setMedicalHistory(request.getMedicalHistory());
        patient.setAllergies(request.getAllergies());

        Patient createdPatient = patientService.createPatientProfile(userId, patient);
        return new ResponseEntity<>(PatientDTO.Response.fromEntity(createdPatient), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR') or @securityService.isPatientOwner(#id, authentication)")
    public ResponseEntity<PatientDTO.Response> getPatientById(@PathVariable Long id) {
        return patientService.findById(id)
                .map(PatientDTO.Response::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR') or @securityService.isCurrentUser(#userId, authentication)")
    public ResponseEntity<PatientDTO.Response> getPatientByUserId(@PathVariable Long userId) {
        return patientService.findByUserId(userId)
                .map(PatientDTO.Response::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR')")
    public ResponseEntity<List<PatientDTO.Response>> getAllPatients() {
        List<Patient> patients = patientService.findAllPatients();
        return ResponseEntity.ok(patients.stream().map(PatientDTO.Response::fromEntity).toList());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isPatientOwner(#id, authentication)")
    public ResponseEntity<PatientDTO.Response> updatePatientProfile(
            @PathVariable Long id,
            @Valid @RequestBody PatientDTO.UpdateRequest request) {

        Patient updatedPatient = patientService.updatePatientProfile(
                id,
                request.getAddress(),
                request.getMedicalHistory(),
                request.getAllergies()
        );

        return ResponseEntity.ok(PatientDTO.Response.fromEntity(updatedPatient));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deletePatientProfile(@PathVariable Long id) {
        patientService.deletePatientProfile(id);
        return ResponseEntity.noContent().build();
    }

    // Retained for backward compatibility
    public static class UpdatePatientRequest extends PatientDTO.UpdateRequest {
    }
}

