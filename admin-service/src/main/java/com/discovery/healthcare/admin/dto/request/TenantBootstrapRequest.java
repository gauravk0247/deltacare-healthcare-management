package com.discovery.healthcare.admin.dto.request;

import com.discovery.healthcare.admin.entity.ThemePreset;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Optional branding and color panel selection supplied when bootstrapping a newly
 * onboarded tenant's white-label {@code ADMIN}, {@code PROVIDER}, and {@code PATIENT} portals.
 */
public record TenantBootstrapRequest(
	ThemePreset themePreset,

	@Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$", message = "Primary color must be a valid hex code (e.g., #0F766E)")
	String primaryColor,

	@Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$", message = "Secondary color must be a valid hex code")
	String secondaryColor,

	@Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$", message = "Accent color must be a valid hex code")
	String accentColor,

	@Size(max = 500)
	String logoUrl,

	@Size(max = 500)
	String darkLogoUrl,

	@Size(max = 500)
	String faviconUrl,

	@Size(max = 255)
	String tagline
) {
	public boolean hasBrandingSelection() {
		return themePreset != null
			|| (primaryColor != null && !primaryColor.isBlank())
			|| (secondaryColor != null && !secondaryColor.isBlank())
			|| (accentColor != null && !accentColor.isBlank())
			|| (logoUrl != null && !logoUrl.isBlank())
			|| (darkLogoUrl != null && !darkLogoUrl.isBlank())
			|| (faviconUrl != null && !faviconUrl.isBlank())
			|| (tagline != null && !tagline.isBlank());
	}
}
