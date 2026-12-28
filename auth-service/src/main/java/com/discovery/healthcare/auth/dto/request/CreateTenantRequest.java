package com.discovery.healthcare.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload to onboard a new US healthcare provider tenant organization,
 * optionally including white-label brand colors or a theme preset to auto-generate
 * the tenant's portal color panel.
 */
public record CreateTenantRequest(
	@NotBlank(message = "Tenant code is required")
	@Pattern(regexp = "^[a-z0-9][a-z0-9-]{2,62}$", message = "Tenant code must be 3-63 lowercase alphanumeric or hyphen characters")
	String tenantCode,

	@NotBlank(message = "Organization name is required")
	@Size(min = 2, max = 200, message = "Organization name must be between 2 and 200 characters")
	String organizationName,

	@NotBlank(message = "Domain is required")
	@Size(min = 3, max = 150, message = "Domain must be between 3 and 150 characters")
	String domain,

	@Pattern(regexp = "^\\d{10}$", message = "US NPI number must be exactly 10 digits")
	String npiNumber,

	@Pattern(regexp = "^[A-Z]{2}$", message = "US state code must be a 2-letter uppercase abbreviation")
	String stateCode,

	@NotBlank(message = "Contact email is required")
	@Email(message = "Contact email must be valid")
	String contactEmail,

	@Size(max = 40, message = "Theme preset must not exceed 40 characters")
	String themePreset,

	@Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$", message = "Primary color must be a valid hex code (e.g., #0F766E)")
	String primaryColor,

	@Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$", message = "Secondary color must be a valid hex code")
	String secondaryColor,

	@Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$", message = "Accent color must be a valid hex code")
	String accentColor,

	@Size(max = 500)
	String logoUrl,

	@Size(max = 255)
	String tagline
) {
	public CreateTenantRequest(
		String tenantCode,
		String organizationName,
		String domain,
		String npiNumber,
		String stateCode,
		String contactEmail
	) {
		this(tenantCode, organizationName, domain, npiNumber, stateCode, contactEmail, null, null, null, null, null, null);
	}
}
