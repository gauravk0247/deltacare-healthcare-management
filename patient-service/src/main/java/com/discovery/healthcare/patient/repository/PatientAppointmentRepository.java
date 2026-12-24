package com.discovery.healthcare.patient.repository;

import com.discovery.healthcare.patient.entity.AppointmentStatus;
import com.discovery.healthcare.patient.entity.PatientAppointment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface PatientAppointmentRepository extends JpaRepository<PatientAppointment, UUID> {

	long countByStatusIn(java.util.Collection<AppointmentStatus> statuses);

	long countByPatientIdAndStatusIn(UUID patientId, java.util.Collection<AppointmentStatus> statuses);

	@Query("""
		SELECT a FROM PatientAppointment a
		WHERE (:patientId IS NULL OR a.patientId = :patientId)
		  AND (:providerId IS NULL OR a.providerId = :providerId)
		  AND (:status IS NULL OR a.status = :status)
		  AND (:from IS NULL OR a.scheduledStart >= :from)
		  AND (:to IS NULL OR a.scheduledStart <= :to)
		""")
	Page<PatientAppointment> searchAppointments(
		@Param("patientId") UUID patientId,
		@Param("providerId") UUID providerId,
		@Param("status") AppointmentStatus status,
		@Param("from") Instant from,
		@Param("to") Instant to,
		Pageable pageable
	);
}
