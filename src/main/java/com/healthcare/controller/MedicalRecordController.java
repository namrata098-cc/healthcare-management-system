package com.healthcare.controller;

import com.healthcare.dto.MedicalRecordDTO;
import com.healthcare.entity.MedicalRecord;
import com.healthcare.service.MedicalRecordService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medical-records")
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;

    public MedicalRecordController(MedicalRecordService medicalRecordService) {
        this.medicalRecordService = medicalRecordService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or (hasRole('DOCTOR') and @securityService.isDoctorOwner(#request.doctorId, authentication))")
    public ResponseEntity<MedicalRecordDTO.Response> createRecord(
            @Valid @RequestBody MedicalRecordDTO.CreateRequest request) {

        MedicalRecord record = new MedicalRecord();
        record.setDiagnosis(request.getDiagnosis());
        record.setPrescription(request.getPrescription());
        record.setLabResults(request.getLabResults());
        record.setFollowUpNotes(request.getFollowUpNotes());

        MedicalRecord created = medicalRecordService.createRecord(
                request.getPatientId(),
                request.getDoctorId(),
                request.getAppointmentId(),
                record
        );

        return new ResponseEntity<>(MedicalRecordDTO.Response.fromEntity(created), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isMedicalRecordViewer(#id, authentication)")
    public ResponseEntity<MedicalRecordDTO.Response> getRecordById(@PathVariable Long id) {
        return medicalRecordService.findById(id)
                .map(MedicalRecordDTO.Response::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR') or @securityService.isPatientOwner(#patientId, authentication)")
    public ResponseEntity<List<MedicalRecordDTO.Response>> getPatientRecords(
            @PathVariable Long patientId) {

        List<MedicalRecord> records = medicalRecordService.findByPatient(patientId);
        return ResponseEntity.ok(records.stream().map(MedicalRecordDTO.Response::fromEntity).toList());
    }

    @GetMapping("/doctor/{doctorId}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isDoctorOwner(#doctorId, authentication)")
    public ResponseEntity<List<MedicalRecordDTO.Response>> getDoctorRecords(
            @PathVariable Long doctorId) {

        List<MedicalRecord> records = medicalRecordService.findByDoctor(doctorId);
        return ResponseEntity.ok(records.stream().map(MedicalRecordDTO.Response::fromEntity).toList());
    }

    @GetMapping("/appointment/{appointmentId}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isAppointmentParticipant(#appointmentId, authentication)")
    public ResponseEntity<MedicalRecordDTO.Response> getRecordByAppointment(
            @PathVariable Long appointmentId) {

        return medicalRecordService.findByAppointment(appointmentId)
                .map(MedicalRecordDTO.Response::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/patient/{patientId}/doctor/{doctorId}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('DOCTOR') and @securityService.isDoctorOwner(#doctorId, authentication)) or (hasRole('PATIENT') and @securityService.isPatientOwner(#patientId, authentication))")
    public ResponseEntity<List<MedicalRecordDTO.Response>> getRecordsByPatientAndDoctor(
            @PathVariable Long patientId,
            @PathVariable Long doctorId) {

        List<MedicalRecord> records = medicalRecordService.findByPatientAndDoctor(patientId, doctorId);
        return ResponseEntity.ok(records.stream().map(MedicalRecordDTO.Response::fromEntity).toList());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isMedicalRecordDoctor(#id, authentication)")
    public ResponseEntity<MedicalRecordDTO.Response> updateRecord(
            @PathVariable Long id,
            @Valid @RequestBody MedicalRecordDTO.UpdateRequest request) {

        MedicalRecord updatedRecord = medicalRecordService.updateRecord(
                id,
                request.getDiagnosis(),
                request.getPrescription(),
                request.getLabResults(),
                request.getFollowUpNotes()
        );

        return ResponseEntity.ok(MedicalRecordDTO.Response.fromEntity(updatedRecord));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteRecord(@PathVariable Long id) {
        medicalRecordService.deleteRecord(id);
        return ResponseEntity.noContent().build();
    }

    // Retained for backward compatibility
    public static class CreateRecordRequest extends MedicalRecordDTO.CreateRequest {
    }

    public static class UpdateRecordRequest extends MedicalRecordDTO.UpdateRequest {
    }
}
