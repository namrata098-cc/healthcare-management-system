package com.healthcare.controller;

import com.healthcare.dto.MedicationReminderDTO;
import com.healthcare.entity.MedicationReminder;
import com.healthcare.service.MedicationReminderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medication-reminders")
public class MedicationReminderController {

    private final MedicationReminderService medicationReminderService;

    public MedicationReminderController(MedicationReminderService medicationReminderService) {
        this.medicationReminderService = medicationReminderService;
    }

    @PostMapping("/patient/{patientId}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isPatientOwner(#patientId, authentication)")
    public ResponseEntity<MedicationReminderDTO.Response> createReminder(
            @PathVariable Long patientId,
            @Valid @RequestBody MedicationReminderDTO.CreateRequest request) {

        MedicationReminder reminder = new MedicationReminder();
        reminder.setMedicationName(request.getMedicationName());
        reminder.setDosage(request.getDosage());
        reminder.setSchedule(request.getSchedule());
        reminder.setStartDate(request.getStartDate());
        reminder.setEndDate(request.getEndDate());
        reminder.setInstructions(request.getInstructions());

        MedicationReminder created = medicationReminderService.createReminder(patientId, reminder);
        return new ResponseEntity<>(MedicationReminderDTO.Response.fromEntity(created), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isMedicationReminderOwner(#id, authentication)")
    public ResponseEntity<MedicationReminderDTO.Response> getReminderById(@PathVariable Long id) {
        return medicationReminderService.findById(id)
                .map(MedicationReminderDTO.Response::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isPatientOwner(#patientId, authentication)")
    public ResponseEntity<List<MedicationReminderDTO.Response>> getRemindersByPatient(
            @PathVariable Long patientId) {

        List<MedicationReminder> reminders = medicationReminderService.findByPatient(patientId);
        return ResponseEntity.ok(reminders.stream().map(MedicationReminderDTO.Response::fromEntity).toList());
    }

    @GetMapping("/patient/{patientId}/active")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isPatientOwner(#patientId, authentication)")
    public ResponseEntity<List<MedicationReminderDTO.Response>> getActiveRemindersByPatient(
            @PathVariable Long patientId) {

        List<MedicationReminder> reminders = medicationReminderService.findActiveByPatient(patientId);
        return ResponseEntity.ok(reminders.stream().map(MedicationReminderDTO.Response::fromEntity).toList());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isMedicationReminderOwner(#id, authentication)")
    public ResponseEntity<MedicationReminderDTO.Response> updateReminder(
            @PathVariable Long id,
            @Valid @RequestBody MedicationReminderDTO.UpdateRequest request) {

        MedicationReminder updated = medicationReminderService.updateReminder(
                id,
                request.getDosage(),
                request.getSchedule(),
                request.getEndDate(),
                request.getActive(),
                request.getInstructions()
        );

        return ResponseEntity.ok(MedicationReminderDTO.Response.fromEntity(updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isMedicationReminderOwner(#id, authentication)")
    public ResponseEntity<Void> deleteReminder(@PathVariable Long id) {
        medicationReminderService.deleteReminder(id);
        return ResponseEntity.noContent().build();
    }
}
