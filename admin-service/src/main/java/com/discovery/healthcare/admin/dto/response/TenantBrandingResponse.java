package com.discovery.healthcare.admin.dto.response;

import java.time.Instant;
import java.util.UUID;

/**
 * Full white-label company branding representation returned by admin endpoints.
 */
public record TenantBrandingResponse(
	UUID id,
	UUID tenantId,
	String tenantCode,
	String companyDisplayName,
	String legalName,
	String tagline,
	String logoUrl,
	String darkLogoUrl,
	String faviconUrl,
	String primaryColor,
	String secondaryColor,
	String accentColor,
	String themePreset,
	ColorPaletteResponse colorPalette,
	String customDomain,
	String adminPortalUrl,
	String providerPortalUrl,
	String patientPortalUrl,
	String supportEmail,
	String supportPhone,
	String websiteUrl,
	String footerText,
	String defaultTimezone,
	String defaultLocale,
	boolean active,
	Instant createdAt,
	Instant updatedAt
) {
}
