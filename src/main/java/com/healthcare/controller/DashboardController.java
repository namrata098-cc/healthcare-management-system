package com.healthcare.controller;

import com.healthcare.entity.Patient;
import com.healthcare.entity.User;
import com.healthcare.repository.UserRepository;
import com.healthcare.service.AppointmentService;
import com.healthcare.service.DoctorService;
import com.healthcare.service.HealthTimelineService;
import com.healthcare.service.MedicationReminderService;
import com.healthcare.service.PatientService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Collections;

@Controller
public class DashboardController {
    private final DoctorService doctorService;
    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final MedicationReminderService medicationReminderService;
    private final HealthTimelineService healthTimelineService;
    private final UserRepository userRepository;

    public DashboardController(
            DoctorService doctorService,
            PatientService patientService,
            AppointmentService appointmentService,
            MedicationReminderService medicationReminderService,
            HealthTimelineService healthTimelineService,
            UserRepository userRepository) {
        this.doctorService = doctorService;
        this.patientService = patientService;
        this.appointmentService = appointmentService;
        this.medicationReminderService = medicationReminderService;
        this.healthTimelineService = healthTimelineService;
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
        model.addAttribute("totalDoctors", doctorService.findAllDoctors().size());
        model.addAttribute("totalPatients", patientService.findAllPatients().size());
        model.addAttribute("totalAppointments", appointmentService.countAppointments());
        model.addAttribute("pendingAppointments", appointmentService.countPendingAppointments());

        return "admin-dashboard";
    }

    @GetMapping("/doctor/dashboard")
    @PreAuthorize("hasRole('DOCTOR')")
    public String doctorDashboard() {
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
