package com.discovery.healthcare.auth.dto.response;

import java.time.Instant;
import java.util.UUID;

/**
 * Public view of a US healthcare provider tenant organization.
 */
public record TenantResponse(
	UUID id,
	String tenantCode,
	String organizationName,
	String domain,
	String npiNumber,
	String stateCode,
	String contactEmail,
	String keycloakOrgId,
	boolean active,
	Instant createdAt,
	Instant updatedAt
) {
}
