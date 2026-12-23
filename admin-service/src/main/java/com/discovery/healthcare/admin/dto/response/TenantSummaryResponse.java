package com.discovery.healthcare.admin.dto.response;

import com.discovery.healthcare.admin.entity.MigrationStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Fast summary row for the SuperAdmin/Admin tenant directory listing.
 */
public record TenantSummaryResponse(
	UUID id,
	String tenantCode,
	String organizationName,
	String domain,
	String npiNumber,
	String stateCode,
	String contactEmail,
	String keycloakRealm,
	boolean active,
	boolean brandingConfigured,
	String companyDisplayName,
	String primaryColor,
	String customDomain,
	long enabledPortalCount,
	long facilityCount,
	MigrationStatus latestMigrationStatus,
	Instant latestMigrationAt,
	Instant createdAt,
	Instant updatedAt
) {
}
