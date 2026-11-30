package com.healthcare.controller;

import com.healthcare.dto.DoctorDTO;
import com.healthcare.entity.Appointment;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.Patient;
import com.healthcare.entity.User;
import com.healthcare.repository.UserRepository;
import com.healthcare.service.AppointmentService;
import com.healthcare.service.DoctorService;
import com.healthcare.service.HealthTimelineService;
import com.healthcare.service.MedicalRecordService;
import com.healthcare.service.MedicationReminderService;
import com.healthcare.service.PatientService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Controller
public class DashboardController {
    private final DoctorService doctorService;
    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final MedicationReminderService medicationReminderService;
    private final HealthTimelineService healthTimelineService;
    private final MedicalRecordService medicalRecordService;
    private final UserRepository userRepository;

    public DashboardController(
            DoctorService doctorService,
            PatientService patientService,
            AppointmentService appointmentService,
            MedicationReminderService medicationReminderService,
            HealthTimelineService healthTimelineService,
            MedicalRecordService medicalRecordService,
            UserRepository userRepository) {
        this.doctorService = doctorService;
        this.patientService = patientService;
        this.appointmentService = appointmentService;
        this.medicationReminderService = medicationReminderService;
        this.healthTimelineService = healthTimelineService;
        this.medicalRecordService = medicalRecordService;
        this.userRepository = userRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication) {
        if (authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/admin/dashboard";
        }

        if (authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_DOCTOR"))) {
            return "redirect:/doctor/dashboard";
        }

        if (authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PATIENT"))) {
            return "redirect:/patient/dashboard";
        }

        return "redirect:/login";
    }

    @GetMapping("/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public String adminDashboard(Model model) {
        List<Doctor> doctors = doctorService.findAllDoctors();
        List<Patient> patients = patientService.findAllPatients();
        List<Appointment> recentAppointments = appointmentService.findAllAppointments();

        model.addAttribute("totalDoctors", doctors.size());
        model.addAttribute("totalPatients", patients.size());
        model.addAttribute("totalAppointments", appointmentService.countAppointments());
        model.addAttribute("pendingAppointments", appointmentService.countPendingAppointments());

        model.addAttribute("doctors", doctors.stream().map(DoctorDTO.Response::fromEntity).toList());
        model.addAttribute("patients", patients);
        model.addAttribute("appointments", recentAppointments);

        return "admin-dashboard";
    }

    @GetMapping("/doctor/dashboard")
    @PreAuthorize("hasRole('DOCTOR')")
    public String doctorDashboard(Authentication authentication, Model model) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email).orElse(null);
        if (user != null) {
            model.addAttribute("currentUser", user);
            Doctor doctor = doctorService.findByUserId(user.getId()).orElse(null);
            if (doctor != null) {
                model.addAttribute("doctor", doctor);

                List<Appointment> docAppointments = appointmentService.findByDoctor(doctor.getId());
                model.addAttribute("appointments", docAppointments);

                // Today's appointments
                LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
                LocalDateTime endOfDay = LocalDate.now().atTime(23, 59, 59);
                List<Appointment> todayVisits = docAppointments.stream()
                        .filter(a -> a.getAppointmentDateTime() != null &&
                                !a.getAppointmentDateTime().isBefore(startOfDay) &&
                                !a.getAppointmentDateTime().isAfter(endOfDay))
                        .toList();
                model.addAttribute("todayVisits", todayVisits);
                model.addAttribute("todayVisitsCount", todayVisits.size());

                // Unique active patients
                long activePatientsCount = docAppointments.stream()
                        .filter(a -> a.getPatient() != null)
                        .map(a -> a.getPatient().getId())
                        .distinct()
                        .count();
                model.addAttribute("activePatientsCount", activePatientsCount);

                // Medical records authored by this doctor
                int clinicalRecordsCount = medicalRecordService.findByDoctor(doctor.getId()).size();
                model.addAttribute("clinicalRecordsCount", clinicalRecordsCount);
            } else {
                model.addAttribute("appointments", Collections.emptyList());
                model.addAttribute("todayVisits", Collections.emptyList());
                model.addAttribute("todayVisitsCount", 0);
                model.addAttribute("activePatientsCount", 0);
                model.addAttribute("clinicalRecordsCount", 0);
            }
        }
        return "doctor-dashboard";
    }

    @GetMapping("/patient/dashboard")
    @PreAuthorize("hasRole('PATIENT')")
    public String patientDashboard(Authentication authentication, Model model) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email).orElse(null);
        if (user != null) {
            model.addAttribute("currentUser", user);
            Patient patient = patientService.findByUserId(user.getId()).orElse(null);
            if (patient != null) {
                model.addAttribute("patient", patient);
                model.addAttribute("medicationReminders", medicationReminderService.findByPatient(patient.getId()));
                model.addAttribute("upcomingFollowUps", appointmentService.findUpcomingFollowUpsByPatient(patient.getId(), null));
                model.addAttribute("timelineEvents", healthTimelineService.getPatientTimeline(patient.getId()));
            } else {
                model.addAttribute("medicationReminders", Collections.emptyList());
                model.addAttribute("upcomingFollowUps", Collections.emptyList());
                model.addAttribute("timelineEvents", Collections.emptyList());
            }
        }
        return "patient-dashboard";
    }
}
