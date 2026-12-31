package com.discovery.healthcare.patient.dto.request;

import com.discovery.healthcare.patient.entity.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record CreatePatientRequest(
	String tenantId,

	UUID authUserId,

	@Size(max = 100)
	String username,

	@Size(min = 8, max = 100)
	String password,

	@Size(max = 64)
	String mrn,

	@NotBlank(message = "First name is required")
	@Size(max = 100)
	String firstName,

	@NotBlank(message = "Last name is required")
	@Size(max = 100)
	String lastName,

	LocalDate dateOfBirth,

	Gender gender,

	@NotBlank(message = "Email is required")
	@Email(message = "Email must be valid")
	String email,

	@Size(max = 32)
	String phone,

	@Size(max = 10)
	String bloodGroup,

	@Size(max = 200)
	String addressLine1,

	@Size(max = 200)
	String addressLine2,

	@Size(max = 100)
	String city,

	@Pattern(regexp = "^[A-Z]{2}$", message = "State code must be a 2-letter uppercase abbreviation")
	String stateCode,

	@Size(max = 20)
	String postalCode,

	@Size(max = 2)
	String countryCode,

	@Size(max = 150)
	String emergencyContactName,

	@Size(max = 32)
	String emergencyContactPhone,

	@Size(max = 60)
	String emergencyContactRelationship,

	@Size(max = 150)
	String insuranceProvider,

	@Size(max = 80)
	String insurancePolicyNumber,

	@Size(max = 80)
	String insuranceGroupNumber,

	UUID primaryProviderId,

	@Size(max = 1000)
	String allergies,

	@Size(max = 1000)
	String notes,

	Boolean provisionLoginAccount,

	Boolean sendInviteEmail
) {
}
