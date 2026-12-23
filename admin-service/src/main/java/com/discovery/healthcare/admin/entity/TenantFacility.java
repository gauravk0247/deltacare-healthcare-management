package com.discovery.healthcare.admin.entity;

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

import java.time.Instant;
import java.util.UUID;

/**
 * Hospital branch, clinic, or care location belonging to a tenant.
 * Uses soft-delete flags ({@code deleted}, {@code deletedAt}) matching platform conventions.
 */
@Entity
@Table(
	name = "tenant_facilities",
	uniqueConstraints = @UniqueConstraint(name = "uk_tf_tenant_facility_code", columnNames = {"tenant_id", "facility_code"}),
	indexes = {
		@Index(name = "idx_tf_tenant_id", columnList = "tenant_id"),
		@Index(name = "idx_tf_tenant_code", columnList = "tenant_code"),
		@Index(name = "idx_tf_active", columnList = "active"),
		@Index(name = "idx_tf_deleted", columnList = "deleted"),
		@Index(name = "idx_tf_npi", columnList = "npi_number")
	}
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantFacility {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "tenant_id", nullable = false)
	private UUID tenantId;

	@Column(name = "tenant_code", nullable = false, length = 64)
	private String tenantCode;

	@Column(name = "facility_code", nullable = false, length = 64)
	private String facilityCode;

	@Column(name = "facility_name", nullable = false, length = 200)
	private String facilityName;

	@Enumerated(EnumType.STRING)
	@Column(name = "facility_type", nullable = false, length = 50)
	private FacilityType facilityType;

	@Column(name = "npi_number", length = 10)
	private String npiNumber;

	@Column(name = "phone", length = 32)
	private String phone;

	@Column(name = "email", length = 150)
	private String email;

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

	@Column(name = "timezone", nullable = false, length = 64)
	@Builder.Default
	private String timezone = "America/New_York";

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
