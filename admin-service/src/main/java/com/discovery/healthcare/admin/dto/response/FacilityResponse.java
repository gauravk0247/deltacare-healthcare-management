package com.discovery.healthcare.admin.dto.response;

import com.discovery.healthcare.admin.entity.FacilityType;

import java.time.Instant;
import java.util.UUID;

/**
 * Hospital facility, clinic, or care location DTO.
 */
public record FacilityResponse(
	UUID id,
	UUID tenantId,
	String tenantCode,
	String facilityCode,
	String facilityName,
	FacilityType facilityType,
	String npiNumber,
	String phone,
	String email,
	String addressLine1,
	String addressLine2,
	String city,
	String stateCode,
	String postalCode,
	String countryCode,
	String timezone,
	boolean active,
	boolean deleted,
	Instant deletedAt,
	Instant createdAt,
	Instant updatedAt
) {
}
