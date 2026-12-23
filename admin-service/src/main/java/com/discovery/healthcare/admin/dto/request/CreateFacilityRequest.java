package com.discovery.healthcare.admin.dto.request;

import com.discovery.healthcare.admin.entity.FacilityType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload to register a new hospital facility, clinic, or care location under a tenant.
 */
public record CreateFacilityRequest(
	@NotBlank(message = "Facility code is required")
	@Pattern(regexp = "^[A-Za-z0-9_-]{2,64}$", message = "Facility code must be 2-64 characters (letters, digits, _, -)")
	String facilityCode,

	@NotBlank(message = "Facility name is required")
	@Size(max = 200)
	String facilityName,

	@NotNull(message = "Facility type is required")
	FacilityType facilityType,

	@Pattern(regexp = "^\\d{10}$", message = "NPI number must be exactly 10 digits")
	String npiNumber,

	@Size(max = 32)
	String phone,

	@Email(message = "Facility email must be valid")
	@Size(max = 150)
	String email,

	@Size(max = 200)
	String addressLine1,

	@Size(max = 200)
	String addressLine2,

	@Size(max = 100)
	String city,

	@Pattern(regexp = "^[A-Za-z]{2}$", message = "State code must be a 2-letter code")
	String stateCode,

	@Size(max = 20)
	String postalCode,

	@Pattern(regexp = "^[A-Za-z]{2}$", message = "Country code must be a 2-letter ISO code")
	String countryCode,

	@Size(max = 64)
	String timezone
) {
}
