package com.discovery.healthcare.admin.dto.request;

import com.discovery.healthcare.admin.entity.ThemePreset;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload to create or replace a hospital tenant's white-label company branding.
 */
public record UpsertTenantBrandingRequest(
	@NotBlank(message = "Company display name is required")
	@Size(max = 200)
	String companyDisplayName,

	@Size(max = 250)
	String legalName,

	@Size(max = 255)
	String tagline,

	@Size(max = 500)
	String logoUrl,

	@Size(max = 500)
	String darkLogoUrl,

	@Size(max = 500)
	String faviconUrl,

	@Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$", message = "Primary color must be a valid hex code (e.g., #0A66C2)")
	String primaryColor,

	@Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$", message = "Secondary color must be a valid hex code")
	String secondaryColor,

	@Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$", message = "Accent color must be a valid hex code")
	String accentColor,

	ThemePreset themePreset,

	@Size(max = 150)
	String customDomain,

	@Size(max = 300)
	String adminPortalUrl,

	@Size(max = 300)
	String providerPortalUrl,

	@Size(max = 300)
	String patientPortalUrl,

	@Email(message = "Support email must be valid")
	@Size(max = 150)
	String supportEmail,

	@Size(max = 32)
	String supportPhone,

	@Size(max = 300)
	String websiteUrl,

	@Size(max = 500)
	String footerText,

	@Size(max = 64)
	String defaultTimezone,

	@Size(max = 20)
	String defaultLocale,

	Boolean active
) {
}
