package com.discovery.healthcare.admin.dto.response;

import java.util.List;

/**
 * Lightweight, cache-friendly white-label payload served to unauthenticated Admin, Provider,
 * and Patient portals on initial page load (resolved by domain or tenantCode).
 */
public record PublicBrandingResponse(
	String tenantCode,
	String companyDisplayName,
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
	String supportEmail,
	String supportPhone,
	String websiteUrl,
	String footerText,
	String defaultTimezone,
	String defaultLocale,
	List<TenantPortalConfigResponse> portals
) {
}
