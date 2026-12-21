package com.discovery.healthcare.auth.service;

import com.discovery.healthcare.auth.entity.Role;

import java.util.Optional;

/**
 * Contract for synchronizing multi-tenant organizations, users, roles, and OIDC tokens with Keycloak.
 */
public interface KeycloakIdentityService {

	record KeycloakTokenPayload(
		String accessToken,
		String refreshToken,
		String tokenType,
		long expiresIn,
		long refreshExpiresIn
	) {
	}

	String createOrganization(String tenantCode, String organizationName, String domain);

	void updateOrganizationEnabled(String keycloakOrgId, boolean enabled);

	void addUserToOrganization(String keycloakOrgId, String keycloakUserId);

	String createUser(
		String tenantId,
		String keycloakOrgId,
		String username,
		String email,
		String fullName,
		String rawPassword,
		Role role
	);

	Optional<String> findUserIdByUsername(String username);

	void ensureRealmRoleAssigned(String keycloakUserId, Role role);

	void replaceRealmRole(String keycloakUserId, Role previousRole, Role newRole);

	void updateUserProfile(String keycloakUserId, String email, String fullName, Boolean enabled);

	void resetPassword(String keycloakUserId, String newPassword);

	void updateUserEnabled(String keycloakUserId, boolean enabled);

	void deleteUser(String keycloakUserId);

	KeycloakTokenPayload login(String username, String password);

	KeycloakTokenPayload refresh(String refreshToken);

	void logout(String refreshToken);
}
