package com.healthcare.repository;

import com.healthcare.entity.Appointment;
import com.healthcare.entity.Appointment.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for {@link Appointment} entities.
 *
 * <p>Provides CRUD operations and domain-specific derived queries
 * for managing appointments between patients and doctors.
 */
@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /**
     * Get all appointments booked by a specific patient.
     */
    List<Appointment> findByPatientId(Long patientId);

    /**
     * Get all appointments assigned to a specific doctor.
     */
    List<Appointment> findByDoctorId(Long doctorId);

    /**
     * Get all appointments with a specific status (e.g., PENDING, CONFIRMED).
     */
    List<Appointment> findByStatus(Status status);

    /**
     * Get all appointments for a patient filtered by status.
     * Example use: show a patient their upcoming (CONFIRMED) appointments.
     */
    List<Appointment> findByPatientIdAndStatus(Long patientId, Status status);

    /**
     * Get all appointments for a doctor filtered by status.
     * Example use: show a doctor their pending requests.
     */
    List<Appointment> findByDoctorIdAndStatus(Long doctorId, Status status);

    /**
     * Find all appointments scheduled within a date/time range.
     * Useful for checking scheduling conflicts or generating daily reports.
     */
    List<Appointment> findByAppointmentDateTimeBetween(LocalDateTime start, LocalDateTime end);

    long countByStatus(Status status);

    /**
     * Check if a doctor has an active appointment at a specific date/time.
     */
    boolean existsByDoctorIdAndAppointmentDateTimeAndStatusIn(Long doctorId, LocalDateTime dateTime, List<Status> statuses);

    /**
     * Check if a patient has an active appointment at a specific date/time.
     */
    boolean existsByPatientIdAndAppointmentDateTimeAndStatusIn(Long patientId, LocalDateTime dateTime, List<Status> statuses);

    /**
     * Check if a doctor has an active appointment at a specific date/time excluding a specific appointment (for rescheduling).
     */
    boolean existsByDoctorIdAndAppointmentDateTimeAndStatusInAndIdNot(Long doctorId, LocalDateTime dateTime, List<Status> statuses, Long id);

    /**
     * Check if a patient has an active appointment at a specific date/time excluding a specific appointment (for rescheduling).
     */
    boolean existsByPatientIdAndAppointmentDateTimeAndStatusInAndIdNot(Long patientId, LocalDateTime dateTime, List<Status> statuses, Long id);

    /**
     * Find upcoming follow-up appointments for a patient.
     */
    @Query("SELECT a FROM Appointment a WHERE a.patient.id = :patientId " +
           "AND (a.followUp = true OR (a.reason IS NOT NULL AND (LOWER(a.reason) LIKE '%follow-up%' OR LOWER(a.reason) LIKE '%followup%' OR LOWER(a.reason) LIKE '%follow up%'))) " +
           "AND a.appointmentDateTime > :now " +
           "AND a.status IN :statuses " +
           "ORDER BY a.appointmentDateTime ASC")
    List<Appointment> findUpcomingFollowUps(
            @Param("patientId") Long patientId,
            @Param("now") LocalDateTime now,
            @Param("statuses") List<Status> statuses);
}
