package com.discovery.healthcare.provider.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PortalBrandingInfo(
	String tenantCode,
	String portalType,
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
	String customDomain,
	String portalUrl,
	String supportEmail,
	String supportPhone,
	String footerText,
	String defaultTimezone,
	String defaultLocale,
	PortalSettings portal
) {
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record PortalSettings(
		boolean enabled,
		boolean allowSelfRegistration,
		boolean mfaRequired,
		boolean ssoEnabled,
		int sessionTimeoutMinutes,
		List<String> enabledModules,
		String welcomeMessage
	) {
	}
}
