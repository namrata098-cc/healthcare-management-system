package com.healthcare.service;

import com.healthcare.dto.HealthTimelineDTO;
import com.healthcare.dto.HealthTimelineDTO.EventResponse;
import com.healthcare.dto.HealthTimelineDTO.EventType;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.MedicalRecord;
import com.healthcare.entity.MedicationReminder;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.MedicalRecordRepository;
import com.healthcare.repository.MedicationReminderRepository;
import com.healthcare.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Service that builds a unified personal health timeline for a patient,
 * combining appointments, medical records, and medication events sorted chronologically (newest first).
 */
@Service
@Transactional(readOnly = true, rollbackFor = Exception.class)
public class HealthTimelineService {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final MedicationReminderRepository medicationReminderRepository;

    public HealthTimelineService(PatientRepository patientRepository,
                                 AppointmentRepository appointmentRepository,
                                 MedicalRecordRepository medicalRecordRepository,
                                 MedicationReminderRepository medicationReminderRepository) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.medicationReminderRepository = medicationReminderRepository;
    }

    /**
     * Retrieve the chronological personal health timeline for a patient.
     *
     * @param patientId ID of the patient
     * @return List of timeline events sorted newest first
     */
    public List<EventResponse> getPatientTimeline(Long patientId) {
        // Validate patient exists
        patientRepository.findById(patientId)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with id: " + patientId));

        List<EventResponse> events = new ArrayList<>();

        // 1. Appointments (past and upcoming)
        List<Appointment> appointments = appointmentRepository.findByPatientId(patientId);
        if (appointments != null) {
            for (Appointment a : appointments) {
                LocalDateTime dt = a.getAppointmentDateTime() != null ? a.getAppointmentDateTime() : a.getCreatedAt();
                if (dt == null) {
                    dt = LocalDateTime.now();
                }

                String doctorName = (a.getDoctor() != null && a.getDoctor().getUser() != null)
                        ? a.getDoctor().getUser().getFullName() : null;

                String title;
                if (a.isFollowUp()) {
                    title = doctorName != null ? "Follow-up Appointment with " + doctorName : "Follow-up Appointment";
                } else {
                    title = doctorName != null ? "Appointment with " + doctorName : "Appointment";
                }

                StringBuilder desc = new StringBuilder();
                desc.append("Status: ").append(a.getStatus() != null ? a.getStatus().name() : "PENDING");
                if (a.getReason() != null && !a.getReason().isBlank()) {
                    desc.append(" | Reason: ").append(a.getReason());
                }

                events.add(new EventResponse(EventType.APPOINTMENT, dt, title, desc.toString(), a.getId()));
            }
        }

        // 2. Medical Records
        List<MedicalRecord> records = medicalRecordRepository.findByPatientIdOrderByRecordDateDesc(patientId);
        if (records != null) {
            for (MedicalRecord r : records) {
                LocalDateTime dt = r.getRecordDate() != null ? r.getRecordDate() : LocalDateTime.now();

                String diagnosis = (r.getDiagnosis() != null && !r.getDiagnosis().isBlank())
                        ? r.getDiagnosis() : "Clinical Consultation";
                String title = "Medical Record: " + diagnosis;

                String doctorName = (r.getDoctor() != null && r.getDoctor().getUser() != null)
                        ? r.getDoctor().getUser().getFullName() : null;

                StringBuilder desc = new StringBuilder();
                if (doctorName != null) {
                    desc.append("Doctor: ").append(doctorName);
                }
                if (r.getFollowUpNotes() != null && !r.getFollowUpNotes().isBlank()) {
                    if (!desc.isEmpty()) desc.append(" | ");
                    desc.append("Notes: ").append(r.getFollowUpNotes());
                } else if (r.getPrescription() != null && !r.getPrescription().isBlank()) {
                    if (!desc.isEmpty()) desc.append(" | ");
                    desc.append("Prescription: ").append(r.getPrescription());
                }
                if (desc.isEmpty()) {
                    desc.append("Consultation record updated");
                }

                events.add(new EventResponse(EventType.MEDICAL_RECORD, dt, title, desc.toString(), r.getId()));
            }
        }

        // 3. Medication Reminders (start and end events)
        List<MedicationReminder> reminders = medicationReminderRepository.findByPatientIdOrderByStartDateDesc(patientId);
        if (reminders != null) {
            for (MedicationReminder m : reminders) {
                String medName = (m.getMedicationName() != null && !m.getMedicationName().isBlank())
                        ? m.getMedicationName() : "Prescribed Medication";
                String dosage = (m.getDosage() != null && !m.getDosage().isBlank()) ? m.getDosage() : "As directed";
                String schedule = (m.getSchedule() != null && !m.getSchedule().isBlank()) ? m.getSchedule() : null;

                // Start event
                LocalDateTime startDt = m.getStartDate() != null
                        ? m.getStartDate().atStartOfDay()
                        : (m.getCreatedAt() != null ? m.getCreatedAt() : LocalDateTime.now());
                String startTitle = "Started Medication: " + medName;
                String startDesc = "Dosage: " + dosage + (schedule != null ? " (" + schedule + ")" : "");
                events.add(new EventResponse(EventType.MEDICATION_START, startDt, startTitle, startDesc, m.getId()));

                // End event (if present)
                if (m.getEndDate() != null) {
                    LocalDateTime endDt = m.getEndDate().atTime(23, 59, 59);
                    String endTitle = "Ended Medication: " + medName;
                    String endDesc = "Completed course: " + dosage;
                    events.add(new EventResponse(EventType.MEDICATION_END, endDt, endTitle, endDesc, m.getId()));
                }
            }
        }

        // 4. Sort chronologically: newest first
        events.sort(Comparator.comparing(EventResponse::getEventDateTime, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(EventResponse::getReferenceId, Comparator.nullsLast(Comparator.reverseOrder())));

        return events;
    }
}
