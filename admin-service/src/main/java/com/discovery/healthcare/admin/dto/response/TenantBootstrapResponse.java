package com.discovery.healthcare.admin.dto.response;

import java.util.List;
import java.util.UUID;

/**
 * Result of idempotently bootstrapping a hospital tenant's white-label branding
 * and default {@code ADMIN}, {@code PROVIDER}, and {@code PATIENT} portals.
 */
public record TenantBootstrapResponse(
	UUID tenantId,
	String tenantCode,
	boolean brandingCreated,
	TenantBrandingResponse branding,
	List<TenantPortalConfigResponse> portals
) {
}
