package com.discovery.healthcare.admin.dto.response;

import com.discovery.healthcare.admin.entity.PortalType;

/**
 * Single-portal white-label payload returned to the Admin, Provider, or Patient UI prior to login.
 */
public record PublicPortalBrandingResponse(
	String tenantCode,
	PortalType portalType,
	boolean portalEnabled,
	String companyDisplayName,
	String portalTitle,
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
	String portalUrl,
	String supportEmail,
	String supportPhone,
	String websiteUrl,
	String footerText,
	String defaultTimezone,
	String defaultLocale,
	TenantPortalConfigResponse portal
) {
}
