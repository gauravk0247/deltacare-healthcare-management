package com.discovery.healthcare.admin.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.Instant;
import java.util.UUID;

/**
 * Read-only view of the platform {@code tenants} table managed by auth-service and Liquibase.
 */
@Entity
@Immutable
@Table(name = "tenants")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class TenantRecord {

	@Id
	private UUID id;

	@Column(name = "tenant_code", nullable = false, length = 64)
	private String tenantCode;

	@Column(name = "organization_name", nullable = false, length = 200)
	private String organizationName;

	@Column(name = "domain", nullable = false, length = 150)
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
	private boolean active;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
}
