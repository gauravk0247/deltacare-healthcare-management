package com.discovery.healthcare.patient.dto.response;

import com.discovery.healthcare.patient.entity.Gender;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record PatientResponse(
	UUID id,
	String tenantId,
	UUID authUserId,
	String username,
	String mrn,
	String firstName,
	String lastName,
	String fullName,
	LocalDate dateOfBirth,
	Gender gender,
	String email,
	String phone,
	String bloodGroup,
	String addressLine1,
	String addressLine2,
	String city,
	String stateCode,
	String postalCode,
	String countryCode,
	String emergencyContactName,
	String emergencyContactPhone,
	String emergencyContactRelationship,
	String insuranceProvider,
	String insurancePolicyNumber,
	String insuranceGroupNumber,
	UUID primaryProviderId,
	String allergies,
	String notes,
	boolean active,
	boolean deleted,
	Instant deletedAt,
	Instant createdAt,
	Instant updatedAt
) {
}
