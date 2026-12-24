package com.discovery.healthcare.provider.dto.response;

import com.discovery.healthcare.provider.entity.ProviderType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProviderResponse(
	UUID id,
	String tenantId,
	UUID authUserId,
	String username,
	String providerCode,
	String npiNumber,
	String firstName,
	String lastName,
	String fullName,
	String email,
	String phone,
	ProviderType providerType,
	String specialty,
	String credentials,
	String licenseNumber,
	String licenseState,
	UUID facilityId,
	String department,
	String bio,
	BigDecimal consultationFee,
	boolean acceptingNewPatients,
	boolean telehealthEnabled,
	boolean active,
	boolean deleted,
	Instant deletedAt,
	Instant createdAt,
	Instant updatedAt
) {
}
