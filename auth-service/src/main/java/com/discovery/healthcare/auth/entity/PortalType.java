package com.discovery.healthcare.auth.entity;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Arrays;

/**
 * White-label healthcare portal types supported per tenant.
 */
public enum PortalType {
	ADMIN,
	PROVIDER,
	PATIENT;

	public boolean allowsRole(Role role) {
		if (role == null) {
			return false;
		}
		return switch (this) {
			case ADMIN -> role == Role.SUPER_ADMIN || role == Role.ADMIN;
			case PROVIDER -> role == Role.PROVIDER
				|| role == Role.NURSE
				|| role == Role.STAFF
				|| role == Role.RECEPTIONIST
				|| role == Role.BILLING_SPECIALIST;
			case PATIENT -> role == Role.PATIENT;
		};
	}

	@JsonCreator
	public static PortalType fromValue(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String normalized = raw.trim().toUpperCase();
		return Arrays.stream(values())
			.filter(value -> value.name().equals(normalized))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unsupported portal type: " + raw));
	}
}
