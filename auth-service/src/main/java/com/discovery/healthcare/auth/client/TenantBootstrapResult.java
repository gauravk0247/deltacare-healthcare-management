package com.discovery.healthcare.auth.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.UUID;

/**
 * Result returned by {@code admin-service} after bootstrapping default white-label branding and portals.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TenantBootstrapResult(
	UUID tenantId,
	String tenantCode,
	boolean brandingCreated,
	List<PortalSummary> portals,
	String errorMessage
) {
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record PortalSummary(
		String portalType,
		boolean enabled,
		boolean allowSelfRegistration,
		String portalTitle,
		String portalUrl
	) {
	}
}
