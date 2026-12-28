package com.discovery.healthcare.auth.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Result returned by {@code admin-service} after bootstrapping white-label branding,
 * generated color panel, and portals.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TenantBootstrapResult(
	UUID tenantId,
	String tenantCode,
	boolean brandingCreated,
	BrandingSummary branding,
	List<PortalSummary> portals,
	String errorMessage
) {
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record BrandingSummary(
		String themePreset,
		String primaryColor,
		String secondaryColor,
		String accentColor,
		Map<String, Object> colorPalette
	) {
	}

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
