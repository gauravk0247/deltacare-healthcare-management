package com.discovery.healthcare.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload to update an existing US healthcare provider tenant organization.
 */
public record UpdateTenantRequest(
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
	String contactEmail
) {
}
