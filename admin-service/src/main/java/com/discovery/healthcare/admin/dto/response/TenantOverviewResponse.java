package com.discovery.healthcare.admin.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Aggregated detail view for a single hospital tenant in the SuperAdmin/Admin UI.
 */
public record TenantOverviewResponse(
	UUID id,
	String tenantCode,
	String organizationName,
	String domain,
	String npiNumber,
	String stateCode,
	String contactEmail,
	String keycloakOrgId,
	String keycloakRealm,
	boolean active,
	long facilityCount,
	long activeFacilityCount,
	TenantBrandingResponse branding,
	List<TenantPortalConfigResponse> portals,
	MigrationHistoryResponse latestMigration,
	Instant createdAt,
	Instant updatedAt
) {
}
