package com.discovery.healthcare.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

import java.time.Instant;
import java.util.UUID;

/**
 * Platform-level registry of US healthcare provider organizations (tenants).
 * Each tenant maps to a {@code tenant_id} discriminator in PostgreSQL and a Keycloak Organization.
 */
@Entity
@Table(
	name = "tenants",
	indexes = {
		@Index(name = "idx_tenants_code", columnList = "tenant_code"),
		@Index(name = "idx_tenants_npi", columnList = "npi_number")
	}
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Tenant {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "tenant_code", nullable = false, unique = true, length = 64)
	private String tenantCode;

	@Column(name = "organization_name", nullable = false, length = 200)
	private String organizationName;

	@Column(name = "domain", nullable = false, unique = true, length = 150)
	private String domain;

	@Column(name = "npi_number", length = 10)
	private String npiNumber;

	@Column(name = "state_code", length = 2)
	private String stateCode;

	@Column(name = "contact_email", nullable = false, length = 150)
	private String contactEmail;

	@Column(name = "keycloak_org_id", length = 64)
	private String keycloakOrgId;

	@Column(name = "keycloak_realm", length = 100)
	private String keycloakRealm;

	@Column(nullable = false)
	@Builder.Default
	private boolean active = true;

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
