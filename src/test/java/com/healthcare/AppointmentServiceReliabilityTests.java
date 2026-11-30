package com.healthcare;

import com.healthcare.entity.Appointment;
import com.healthcare.entity.Appointment.Status;
import com.healthcare.entity.Doctor;
import com.healthcare.entity.Patient;
import com.healthcare.entity.User;
import com.healthcare.entity.User.Role;
import com.healthcare.repository.AppointmentRepository;
import com.healthcare.repository.DoctorRepository;
import com.healthcare.repository.PatientRepository;
import com.healthcare.repository.UserRepository;
import com.healthcare.service.AppointmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AppointmentServiceReliabilityTests {

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private UserRepository userRepository;

    private Patient patient1;
    private Patient patient2;
    private Doctor doctor1;

    @BeforeEach
    void setUp() {
        appointmentRepository.deleteAll();
        patientRepository.deleteAll();
        doctorRepository.deleteAll();
        userRepository.deleteAll();

        User u1 = new User("Patient One", "patient1@test.com", "Password@123", Role.PATIENT);
        User u2 = new User("Patient Two", "patient2@test.com", "Password@123", Role.PATIENT);
        User u3 = new User("Doctor One", "doctor1@test.com", "Password@123", Role.DOCTOR);

        userRepository.save(u1);
        userRepository.save(u2);
        userRepository.save(u3);

        patient1 = patientRepository.save(new Patient(u1));
        patient2 = patientRepository.save(new Patient(u2));
        doctor1 = doctorRepository.save(new Doctor("Cardiology", "MD", u3));
    }

    @Test
    void testSuccessfulAppointmentBooking() {
        LocalDateTime time = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        Appointment app = appointmentService.bookAppointment(patient1.getId(), doctor1.getId(), time, "Checkup");

        assertNotNull(app.getId());
        assertEquals(Status.PENDING, app.getStatus());
        assertEquals("Checkup", app.getReason());
    }

    @Test
    void testConflictingDoctorAppointmentRejected() {
        LocalDateTime time = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        appointmentService.bookAppointment(patient1.getId(), doctor1.getId(), time, "Checkup 1");

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                appointmentService.bookAppointment(patient2.getId(), doctor1.getId(), time, "Checkup 2"));

        assertTrue(ex.getMessage().contains("Doctor already has an active appointment"));
    }

    @Test
    void testConflictingPatientAppointmentRejected() {
        LocalDateTime time = LocalDateTime.now().plusDays(3).withHour(11).withMinute(0).withSecond(0).withNano(0);
        appointmentService.bookAppointment(patient1.getId(), doctor1.getId(), time, "Checkup 1");

        User u4 = userRepository.save(new User("Doctor Two", "doctor2@test.com", "Password@123", Role.DOCTOR));
        Doctor doctor2 = doctorRepository.save(new Doctor("Dermatology", "MD", u4));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                appointmentService.bookAppointment(patient1.getId(), doctor2.getId(), time, "Overlapping Patient Appointment"));

        assertTrue(ex.getMessage().contains("Patient already has an active appointment"));
    }

    @Test
    void testAppointmentLifecycleTransitions() {
        LocalDateTime time = LocalDateTime.now().plusDays(4).withHour(14).withMinute(0).withSecond(0).withNano(0);
        Appointment app = appointmentService.bookAppointment(patient1.getId(), doctor1.getId(), time, "Visit");

        // Confirm
        Appointment confirmed = appointmentService.confirmAppointment(app.getId());
        assertEquals(Status.CONFIRMED, confirmed.getStatus());

        // Complete
        Appointment completed = appointmentService.completeAppointment(confirmed.getId());
        assertEquals(Status.COMPLETED, completed.getStatus());

        // Cannot cancel a completed appointment
        assertThrows(IllegalStateException.class, () -> appointmentService.cancelAppointment(completed.getId()));
    }

    @Test
    void testInvalidStatusTransitions() {
        LocalDateTime time = LocalDateTime.now().plusDays(5).withHour(9).withMinute(0).withSecond(0).withNano(0);
        Appointment app = appointmentService.bookAppointment(patient1.getId(), doctor1.getId(), time, "Check");

        // Cannot complete a PENDING appointment directly
        assertThrows(IllegalStateException.class, () -> appointmentService.completeAppointment(app.getId()));

        // Cancel
        appointmentService.cancelAppointment(app.getId());

        // Cannot confirm a CANCELLED appointment
        assertThrows(IllegalStateException.class, () -> appointmentService.confirmAppointment(app.getId()));
    }

    @Test
    void testRescheduleWithConflictRejected() {
        LocalDateTime time1 = LocalDateTime.now().plusDays(6).withHour(10).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime time2 = LocalDateTime.now().plusDays(6).withHour(11).withMinute(0).withSecond(0).withNano(0);

        Appointment app1 = appointmentService.bookAppointment(patient1.getId(), doctor1.getId(), time1, "First");
        Appointment app2 = appointmentService.bookAppointment(patient2.getId(), doctor1.getId(), time2, "Second");

        // Try to reschedule app2 into app1's slot
        assertThrows(IllegalStateException.class, () ->
                appointmentService.rescheduleAppointment(app2.getId(), time1, "Trying to overlap"));
    }

    @Test
    void testPastDateAppointmentRejected() {
        LocalDateTime pastTime = LocalDateTime.now().minusDays(1);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                appointmentService.bookAppointment(patient1.getId(), doctor1.getId(), pastTime, "Past visit"));
        assertTrue(ex.getMessage().contains("future"));
    }

    @Test
    void testSuccessfulRescheduleAndCancellation() {
        LocalDateTime initialTime = LocalDateTime.now().plusDays(7).withHour(10).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime newTime = LocalDateTime.now().plusDays(8).withHour(15).withMinute(0).withSecond(0).withNano(0);

        Appointment app = appointmentService.bookAppointment(patient1.getId(), doctor1.getId(), initialTime, "Initial");
        Appointment rescheduled = appointmentService.rescheduleAppointment(app.getId(), newTime, "Moved to next day");
        assertEquals(newTime, rescheduled.getAppointmentDateTime());
        assertEquals("Moved to next day", rescheduled.getNotes());

        Appointment cancelled = appointmentService.cancelAppointment(rescheduled.getId());
        assertEquals(Status.CANCELLED, cancelled.getStatus());
    }

    @Test
    void testReschedulePastDateRejected() {
        LocalDateTime initialTime = LocalDateTime.now().plusDays(7).withHour(10).withMinute(0).withSecond(0).withNano(0);
        Appointment app = appointmentService.bookAppointment(patient1.getId(), doctor1.getId(), initialTime, "Initial");

        LocalDateTime pastTime = LocalDateTime.now().minusHours(2);
        assertThrows(IllegalArgumentException.class, () ->
                appointmentService.rescheduleAppointment(app.getId(), pastTime, "Invalid past reschedule"));
    }
}
