package com.discovery.healthcare.patient.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.TenantId;

import java.time.Instant;
import java.util.UUID;

/**
 * Multi-tenant patient appointment linking a patient and provider inside a hospital tenant.
 */
@Entity
@Table(
	name = "patient_appointments",
	indexes = {
		@Index(name = "idx_appt_tenant_patient", columnList = "tenant_id,patient_id"),
		@Index(name = "idx_appt_tenant_provider", columnList = "tenant_id,provider_id"),
		@Index(name = "idx_appt_status", columnList = "status")
	}
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientAppointment {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@TenantId
	@Column(name = "tenant_id", nullable = false, length = 64, updatable = false)
	private String tenantId;

	@Column(name = "patient_id", nullable = false)
	private UUID patientId;

	@Column(name = "provider_id", nullable = false)
	private UUID providerId;

	@Column(name = "provider_name", length = 200)
	private String providerName;

	@Column(name = "facility_id")
	private UUID facilityId;

	@Enumerated(EnumType.STRING)
	@Column(name = "appointment_type", nullable = false, length = 30)
	private AppointmentType appointmentType;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 25)
	@Builder.Default
	private AppointmentStatus status = AppointmentStatus.SCHEDULED;

	@Column(name = "scheduled_start", nullable = false)
	private Instant scheduledStart;

	@Column(name = "scheduled_end", nullable = false)
	private Instant scheduledEnd;

	@Column(name = "reason_for_visit", length = 500)
	private String reasonForVisit;

	@Column(name = "clinical_notes", length = 1000)
	private String clinicalNotes;

	@Column(name = "cancellation_reason", length = 500)
	private String cancellationReason;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}
}
