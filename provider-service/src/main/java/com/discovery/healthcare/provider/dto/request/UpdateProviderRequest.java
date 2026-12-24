package com.discovery.healthcare.provider.dto.request;

import com.discovery.healthcare.provider.entity.ProviderType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateProviderRequest(
	@Pattern(regexp = "^\\d{10}$", message = "US NPI number must be exactly 10 digits")
	String npiNumber,

	@Size(max = 100)
	String firstName,

	@Size(max = 100)
	String lastName,

	@Email(message = "Email must be valid")
	String email,

	@Size(max = 32)
	String phone,

	ProviderType providerType,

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

	Boolean active
) {
}
