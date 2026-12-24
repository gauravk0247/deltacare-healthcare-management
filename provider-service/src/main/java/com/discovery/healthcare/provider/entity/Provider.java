package com.discovery.healthcare.provider.entity;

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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Multi-tenant healthcare provider profile isolated by {@code tenant_id} ({@code tenant_code}).
 */
@Entity
@Table(
	name = "providers",
	uniqueConstraints = {
		@UniqueConstraint(name = "uk_providers_tenant_code", columnNames = {"tenant_id", "provider_code"}),
		@UniqueConstraint(name = "uk_providers_tenant_email", columnNames = {"tenant_id", "email"})
	},
	indexes = {
		@Index(name = "idx_providers_tenant", columnList = "tenant_id"),
		@Index(name = "idx_providers_username", columnList = "username"),
		@Index(name = "idx_providers_specialty", columnList = "specialty"),
		@Index(name = "idx_providers_facility", columnList = "facility_id"),
		@Index(name = "idx_providers_active_deleted", columnList = "active,deleted")
	}
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Provider {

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

	@Column(name = "provider_code", nullable = false, length = 64)
	private String providerCode;

	@Column(name = "npi_number", length = 10)
	private String npiNumber;

	@Column(name = "first_name", nullable = false, length = 100)
	private String firstName;

	@Column(name = "last_name", nullable = false, length = 100)
	private String lastName;

	@Column(name = "email", nullable = false, length = 150)
	private String email;

	@Column(name = "phone", length = 32)
	private String phone;

	@Enumerated(EnumType.STRING)
	@Column(name = "provider_type", nullable = false, length = 30)
	private ProviderType providerType;

	@Column(name = "specialty", nullable = false, length = 120)
	private String specialty;

	@Column(name = "credentials", length = 100)
	private String credentials;

	@Column(name = "license_number", length = 64)
	private String licenseNumber;

	@Column(name = "license_state", length = 2)
	private String licenseState;

	@Column(name = "facility_id")
	private UUID facilityId;

	@Column(name = "department", length = 120)
	private String department;

	@Column(name = "bio", length = 1000)
	private String bio;

	@Column(name = "consultation_fee", precision = 10, scale = 2)
	private BigDecimal consultationFee;

	@Column(name = "accepting_new_patients", nullable = false)
	@Builder.Default
	private boolean acceptingNewPatients = true;

	@Column(name = "telehealth_enabled", nullable = false)
	@Builder.Default
	private boolean telehealthEnabled = true;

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
