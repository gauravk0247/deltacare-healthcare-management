package com.discovery.healthcare.auth.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Public view of a US healthcare provider tenant organization.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TenantResponse(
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
	Instant createdAt,
	Instant updatedAt,
	String schemaName,
	String schemaMigrationStatus,
	Boolean brandingInitialized,
	Integer portalsInitialized,
	String themePreset,
	String primaryColor,
	String secondaryColor,
	String accentColor,
	Map<String, Object> colorPalette,
	UserResponse initialAdmin
) {
}
