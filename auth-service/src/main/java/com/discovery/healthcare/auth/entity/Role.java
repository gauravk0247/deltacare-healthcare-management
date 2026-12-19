package com.discovery.healthcare.auth.entity;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Arrays;

/**
 * Centralized role definitions across DeltaCare multi-tenant US healthcare portals.
 * Used to drive both Spring Security authorization and Keycloak realm role mapping.
 */
public enum Role {
	SUPER_ADMIN("Platform Super Administrator", true, true),
	ADMIN("Organization Administrator", false, true),
	PROVIDER("US Healthcare Provider", false, false),
	PATIENT("Patient Portal User", false, false),
	STAFF("Clinical / Administrative Staff", false, false),
	NURSE("Registered Nurse", false, false),
	RECEPTIONIST("Front-Desk Receptionist", false, false),
	BILLING_SPECIALIST("Healthcare Billing Specialist", false, false);

	private final String displayName;
	private final boolean platformScoped;
	private final boolean canManageUsers;

	Role(String displayName, boolean platformScoped, boolean canManageUsers) {
		this.displayName = displayName;
		this.platformScoped = platformScoped;
		this.canManageUsers = canManageUsers;
	}

	public String getDisplayName() {
		return displayName;
	}

	public boolean isPlatformScoped() {
		return platformScoped;
	}

	public boolean isTenantScoped() {
		return !platformScoped;
	}

	public boolean canManageUsers() {
		return canManageUsers;
	}

	public String authority() {
		return "ROLE_" + name();
	}

	@JsonCreator
	public static Role fromValue(String raw) {
		if (raw == null || raw.isBlank()) {
			throw new IllegalArgumentException("Role must not be blank");
		}
		String normalized = raw.trim().toUpperCase().replace('-', '_').replace(' ', '_');
		if ("SUPERADMIN".equals(normalized)) {
			return SUPER_ADMIN;
		}
		return Arrays.stream(values())
			.filter(role -> role.name().equals(normalized))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unsupported role: " + raw));
	}
}
