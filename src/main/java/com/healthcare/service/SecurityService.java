package com.healthcare.service;

import com.healthcare.entity.Appointment;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.Feedback;
import com.healthcare.entity.MedicalRecord;
import com.healthcare.entity.MedicationReminder;
import com.healthcare.entity.Patient;
import com.healthcare.entity.User;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.DoctorRepository;
import com.healthcare.repository.FeedbackRepository;
import com.healthcare.repository.MedicalRecordRepository;
import com.healthcare.repository.MedicationReminderRepository;
import com.healthcare.repository.PatientRepository;
import com.healthcare.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Helper service used for method-level security expressions to verify
 * resource ownership and identity.
 */
@Service("securityService")
@Transactional(readOnly = true)
public class SecurityService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final FeedbackRepository feedbackRepository;
    private final MedicationReminderRepository medicationReminderRepository;

    public SecurityService(UserRepository userRepository,
                           PatientRepository patientRepository,
                           DoctorRepository doctorRepository,
                           AppointmentRepository appointmentRepository,
                           MedicalRecordRepository medicalRecordRepository,
                           FeedbackRepository feedbackRepository,
                           MedicationReminderRepository medicationReminderRepository) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.feedbackRepository = feedbackRepository;
        this.medicationReminderRepository = medicationReminderRepository;
    }

    public boolean isCurrentUser(Long userId, Authentication auth) {
        if (userId == null || auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return userRepository.findById(userId)
                .map(u -> u.getEmail().equalsIgnoreCase(auth.getName()))
                .orElse(false);
    }

    public boolean isPatientOwner(Long patientId, Authentication auth) {
        if (patientId == null || auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return patientRepository.findById(patientId)
                .map(p -> p.getUser() != null && p.getUser().getEmail().equalsIgnoreCase(auth.getName()))
                .orElse(false);
    }

    public boolean isDoctorOwner(Long doctorId, Authentication auth) {
        if (doctorId == null || auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return doctorRepository.findById(doctorId)
                .map(d -> d.getUser() != null && d.getUser().getEmail().equalsIgnoreCase(auth.getName()))
                .orElse(false);
    }

    public boolean isAppointmentParticipant(Long appointmentId, Authentication auth) {
        if (appointmentId == null || auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return appointmentRepository.findById(appointmentId)
                .map(a -> {
                    boolean isPatient = a.getPatient() != null &&
                            a.getPatient().getUser() != null &&
                            a.getPatient().getUser().getEmail().equalsIgnoreCase(auth.getName());
                    boolean isDoctor = a.getDoctor() != null &&
                            a.getDoctor().getUser() != null &&
                            a.getDoctor().getUser().getEmail().equalsIgnoreCase(auth.getName());
                    return isPatient || isDoctor;
                })
                .orElse(false);
    }

    public boolean isAppointmentDoctor(Long appointmentId, Authentication auth) {
        if (appointmentId == null || auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return appointmentRepository.findById(appointmentId)
                .map(a -> a.getDoctor() != null &&
                        a.getDoctor().getUser() != null &&
                        a.getDoctor().getUser().getEmail().equalsIgnoreCase(auth.getName()))
                .orElse(false);
    }

    public boolean isAppointmentPatient(Long appointmentId, Authentication auth) {
        if (appointmentId == null || auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return appointmentRepository.findById(appointmentId)
                .map(a -> a.getPatient() != null &&
                        a.getPatient().getUser() != null &&
                        a.getPatient().getUser().getEmail().equalsIgnoreCase(auth.getName()))
                .orElse(false);
    }

    public boolean isMedicalRecordViewer(Long recordId, Authentication auth) {
        if (recordId == null || auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return medicalRecordRepository.findById(recordId)
                .map(r -> {
                    boolean isPatient = r.getPatient() != null &&
                            r.getPatient().getUser() != null &&
                            r.getPatient().getUser().getEmail().equalsIgnoreCase(auth.getName());
                    boolean isDoctor = r.getDoctor() != null &&
                            r.getDoctor().getUser() != null &&
                            r.getDoctor().getUser().getEmail().equalsIgnoreCase(auth.getName());
                    return isPatient || isDoctor;
                })
                .orElse(false);
    }

    public boolean isMedicalRecordDoctor(Long recordId, Authentication auth) {
        if (recordId == null || auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return medicalRecordRepository.findById(recordId)
                .map(r -> r.getDoctor() != null &&
                        r.getDoctor().getUser() != null &&
                        r.getDoctor().getUser().getEmail().equalsIgnoreCase(auth.getName()))
                .orElse(false);
    }

    public boolean isFeedbackOwner(Long feedbackId, Authentication auth) {
        if (feedbackId == null || auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return feedbackRepository.findById(feedbackId)
                .map(f -> f.getUser() != null && f.getUser().getEmail().equalsIgnoreCase(auth.getName()))
                .orElse(false);
    }

    public boolean isMedicationReminderOwner(Long reminderId, Authentication auth) {
        if (reminderId == null || auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return medicationReminderRepository.findById(reminderId)
                .map(r -> r.getPatient() != null &&
                        r.getPatient().getUser() != null &&
                        r.getPatient().getUser().getEmail().equalsIgnoreCase(auth.getName()))
                .orElse(false);
    }
}
