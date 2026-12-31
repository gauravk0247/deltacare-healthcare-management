package com.discovery.healthcare.provider.dto.request;

import com.discovery.healthcare.provider.entity.ProviderType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateProviderRequest(
	String tenantId,

	UUID authUserId,

	@Size(max = 100)
	String username,

	@Size(min = 8, max = 100)
	String password,

	@NotBlank(message = "Provider code is required")
	@Pattern(regexp = "^[A-Za-z0-9_-]{2,64}$", message = "Provider code must be 2-64 alphanumeric, underscore, or hyphen characters")
	String providerCode,

	@Pattern(regexp = "^\\d{10}$", message = "US NPI number must be exactly 10 digits")
	String npiNumber,

	@NotBlank(message = "First name is required")
	@Size(max = 100)
	String firstName,

	@NotBlank(message = "Last name is required")
	@Size(max = 100)
	String lastName,

	@NotBlank(message = "Email is required")
	@Email(message = "Email must be valid")
	String email,

	@Size(max = 32)
	String phone,

	@NotNull(message = "Provider type is required")
	ProviderType providerType,

	@NotBlank(message = "Specialty is required")
	@Size(max = 120)
	String specialty,

	@Size(max = 100)
	String credentials,

	@Size(max = 64)
	String licenseNumber,

	@Pattern(regexp = "^[A-Z]{2}$", message = "License state must be a 2-letter uppercase abbreviation")
	String licenseState,

	UUID facilityId,

	@Size(max = 120)
	String department,

	@Size(max = 1000)
	String bio,

	@DecimalMin(value = "0.00", message = "Consultation fee must not be negative")
	BigDecimal consultationFee,

	Boolean acceptingNewPatients,

	Boolean telehealthEnabled,

	Boolean provisionLoginAccount,

	Boolean sendInviteEmail
) {
}
