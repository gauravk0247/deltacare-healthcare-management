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
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.TenantId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Multi-tenant patient portal profile isolated by {@code tenant_id} ({@code tenant_code}).
 */
@Entity
@Table(
	name = "patients",
	uniqueConstraints = {
		@UniqueConstraint(name = "uk_patients_tenant_mrn", columnNames = {"tenant_id", "mrn"}),
		@UniqueConstraint(name = "uk_patients_tenant_email", columnNames = {"tenant_id", "email"})
	},
	indexes = {
		@Index(name = "idx_patients_tenant", columnList = "tenant_id"),
		@Index(name = "idx_patients_username", columnList = "username"),
		@Index(name = "idx_patients_primary_provider", columnList = "primary_provider_id"),
		@Index(name = "idx_patients_active_deleted", columnList = "active,deleted")
	}
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Patient {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@TenantId
	@Column(name = "tenant_id", nullable = false, length = 64, updatable = false)
	private String tenantId;

	@Column(name = "auth_user_id")
	private UUID authUserId;

	@Column(name = "username", length = 100)
	private String username;

	@Column(name = "mrn", nullable = false, length = 64)
	private String mrn;

	@Column(name = "first_name", nullable = false, length = 100)
	private String firstName;

	@Column(name = "last_name", nullable = false, length = 100)
	private String lastName;

	@Column(name = "date_of_birth")
	private LocalDate dateOfBirth;

	@Enumerated(EnumType.STRING)
	@Column(name = "gender", length = 20)
	private Gender gender;

	@Column(name = "email", nullable = false, length = 150)
	private String email;

	@Column(name = "phone", length = 32)
	private String phone;

	@Column(name = "blood_group", length = 10)
	private String bloodGroup;

	@Column(name = "address_line1", length = 200)
	private String addressLine1;

	@Column(name = "address_line2", length = 200)
	private String addressLine2;

	@Column(name = "city", length = 100)
	private String city;

	@Column(name = "state_code", length = 2)
	private String stateCode;

	@Column(name = "postal_code", length = 20)
	private String postalCode;

	@Column(name = "country_code", nullable = false, length = 2)
	@Builder.Default
	private String countryCode = "US";

	@Column(name = "emergency_contact_name", length = 150)
	private String emergencyContactName;

	@Column(name = "emergency_contact_phone", length = 32)
	private String emergencyContactPhone;

	@Column(name = "emergency_contact_relationship", length = 60)
	private String emergencyContactRelationship;

	@Column(name = "insurance_provider", length = 150)
	private String insuranceProvider;

	@Column(name = "insurance_policy_number", length = 80)
	private String insurancePolicyNumber;

	@Column(name = "insurance_group_number", length = 80)
	private String insuranceGroupNumber;

	@Column(name = "primary_provider_id")
	private UUID primaryProviderId;

	@Column(name = "allergies", length = 1000)
	private String allergies;

	@Column(name = "notes", length = 1000)
	private String notes;

	@Column(nullable = false)
	@Builder.Default
	private boolean active = true;

	@Column(nullable = false)
	@Builder.Default
	private boolean deleted = false;

	@Column(name = "deleted_at")
	private Instant deletedAt;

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
