package com.healthcare.service;

import com.healthcare.entity.MedicationReminder;
import com.healthcare.entity.Patient;
import com.healthcare.repository.MedicationReminderRepository;
import com.healthcare.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(rollbackFor = Exception.class)
public class MedicationReminderService {

    private final MedicationReminderRepository medicationReminderRepository;
    private final PatientRepository patientRepository;

    public MedicationReminderService(MedicationReminderRepository medicationReminderRepository,
                                     PatientRepository patientRepository) {
        this.medicationReminderRepository = medicationReminderRepository;
        this.patientRepository = patientRepository;
    }

    public MedicationReminder createReminder(Long patientId, MedicationReminder reminder) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with id: " + patientId));

        if (reminder.getStartDate() == null) {
            throw new IllegalArgumentException("Start date is required.");
        }

        if (reminder.getEndDate() != null && reminder.getEndDate().isBefore(reminder.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }

        reminder.setPatient(patient);
        return medicationReminderRepository.save(reminder);
    }

    @Transactional(readOnly = true)
    public Optional<MedicationReminder> findById(Long id) {
        return medicationReminderRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<MedicationReminder> findByPatient(Long patientId) {
        return medicationReminderRepository.findByPatientIdOrderByStartDateDesc(patientId);
    }

    @Transactional(readOnly = true)
    public List<MedicationReminder> findActiveByPatient(Long patientId) {
        return medicationReminderRepository.findByPatientIdAndActiveTrueOrderByStartDateAsc(patientId);
    }

    public MedicationReminder updateReminder(Long id, String dosage, String schedule,
                                            LocalDate endDate, Boolean active, String instructions) {
        MedicationReminder reminder = medicationReminderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Medication reminder not found with id: " + id));

        if (endDate != null && endDate.isBefore(reminder.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }

        if (dosage != null && !dosage.trim().isEmpty()) {
            reminder.setDosage(dosage);
        }
        if (schedule != null && !schedule.trim().isEmpty()) {
            reminder.setSchedule(schedule);
        }
        if (endDate != null) {
            reminder.setEndDate(endDate);
        }
        if (active != null) {
            reminder.setActive(active);
        }
        if (instructions != null) {
            reminder.setInstructions(instructions);
        }

        return medicationReminderRepository.save(reminder);
    }

    public void deleteReminder(Long id) {
        if (!medicationReminderRepository.existsById(id)) {
            throw new IllegalArgumentException("Medication reminder not found with id: " + id);
        }
        medicationReminderRepository.deleteById(id);
    }
}
