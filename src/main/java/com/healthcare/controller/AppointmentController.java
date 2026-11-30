package com.healthcare.controller;

import com.healthcare.dto.AppointmentDTO;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.Appointment.Status;
import com.healthcare.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or @securityService.isPatientOwner(#request.patientId, authentication)")
    public ResponseEntity<AppointmentDTO.Response> bookAppointment(
            @Valid @RequestBody AppointmentDTO.BookRequest request) {

        Appointment appointment = appointmentService.bookAppointment(
                request.getPatientId(),
                request.getDoctorId(),
                request.getAppointmentDateTime(),
                request.getReason(),
                request.getFollowUp()
        );

        return new ResponseEntity<>(AppointmentDTO.Response.fromEntity(appointment), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isAppointmentParticipant(#id, authentication)")
    public ResponseEntity<AppointmentDTO.Response> getAppointmentById(@PathVariable Long id) {
        return appointmentService.findById(id)
                .map(AppointmentDTO.Response::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR') or @securityService.isPatientOwner(#patientId, authentication)")
    public ResponseEntity<List<AppointmentDTO.Response>> getPatientAppointments(
            @PathVariable Long patientId,
            @RequestParam(required = false) Status status) {

        List<Appointment> appointments;
        if (status != null) {
            appointments = appointmentService.findByPatientAndStatus(patientId, status);
        } else {
            appointments = appointmentService.findByPatient(patientId);
        }

        return ResponseEntity.ok(appointments.stream().map(AppointmentDTO.Response::fromEntity).toList());
    }

    @GetMapping({"/patient/{patientId}/follow-ups", "/patient/{patientId}/upcoming-follow-ups"})
    @PreAuthorize("hasRole('ADMIN') or @securityService.isPatientOwner(#patientId, authentication)")
    public ResponseEntity<List<AppointmentDTO.Response>> getUpcomingFollowUps(
            @PathVariable Long patientId,
            @RequestParam(required = false) Status status) {

        List<Appointment> followUps = appointmentService.findUpcomingFollowUpsByPatient(patientId, status);
        return ResponseEntity.ok(followUps.stream().map(AppointmentDTO.Response::fromEntity).toList());
    }

    @GetMapping("/doctor/{doctorId}")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isDoctorOwner(#doctorId, authentication)")
    public ResponseEntity<List<AppointmentDTO.Response>> getDoctorAppointments(
            @PathVariable Long doctorId,
            @RequestParam(required = false) Status status) {

        List<Appointment> appointments;
        if (status != null) {
            appointments = appointmentService.findByDoctorAndStatus(doctorId, status);
        } else {
            appointments = appointmentService.findByDoctor(doctorId);
        }

        return ResponseEntity.ok(appointments.stream().map(AppointmentDTO.Response::fromEntity).toList());
    }

    @GetMapping("/date-range")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR')")
    public ResponseEntity<List<AppointmentDTO.Response>> getAppointmentsByDateRange(
            @RequestParam LocalDateTime start,
            @RequestParam LocalDateTime end) {

        List<Appointment> appointments = appointmentService.findByDateRange(start, end);
        return ResponseEntity.ok(appointments.stream().map(AppointmentDTO.Response::fromEntity).toList());
    }

    @PutMapping("/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isAppointmentDoctor(#id, authentication)")
    public ResponseEntity<AppointmentDTO.Response> confirmAppointment(
            @PathVariable Long id) {

        Appointment appointment = appointmentService.confirmAppointment(id);
        return ResponseEntity.ok(AppointmentDTO.Response.fromEntity(appointment));
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isAppointmentDoctor(#id, authentication)")
    public ResponseEntity<AppointmentDTO.Response> completeAppointment(
            @PathVariable Long id) {

        Appointment appointment = appointmentService.completeAppointment(id);
        return ResponseEntity.ok(AppointmentDTO.Response.fromEntity(appointment));
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isAppointmentParticipant(#id, authentication)")
    public ResponseEntity<AppointmentDTO.Response> cancelAppointment(
            @PathVariable Long id) {

        Appointment appointment = appointmentService.cancelAppointment(id);
        return ResponseEntity.ok(AppointmentDTO.Response.fromEntity(appointment));
    }

    @PutMapping("/{id}/reschedule")
    @PreAuthorize("hasRole('ADMIN') or @securityService.isAppointmentParticipant(#id, authentication)")
    public ResponseEntity<AppointmentDTO.Response> rescheduleAppointment(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentDTO.RescheduleRequest request) {

        Appointment appointment = appointmentService.rescheduleAppointment(
                id,
                request.getNewDateTime(),
                request.getNotes()
        );

        return ResponseEntity.ok(AppointmentDTO.Response.fromEntity(appointment));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteAppointment(@PathVariable Long id) {
        appointmentService.deleteAppointment(id);
        return ResponseEntity.noContent().build();
    }

    // Retained for backward compatibility
    public static class BookAppointmentRequest extends AppointmentDTO.BookRequest {
    }

    public static class RescheduleAppointmentRequest extends AppointmentDTO.RescheduleRequest {
    }
}

