package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.config.KeycloakProperties;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.exception.ExternalAuthProviderException;
import com.discovery.healthcare.auth.exception.UnauthorizedException;
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * RestClient-based implementation of {@link KeycloakIdentityService} for Keycloak 26
 * multi-tenant Organizations, user {@code tenant_id} attributes, OIDC tokens, and Admin APIs.
 */
@Service
@Slf4j
public class KeycloakIdentityServiceImpl implements KeycloakIdentityService {

	private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE = new ParameterizedTypeReference<>() {};
	private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST_OF_MAPS_TYPE = new ParameterizedTypeReference<>() {};

	private final KeycloakProperties properties;
	private final RestClient restClient;

	public KeycloakIdentityServiceImpl(KeycloakProperties properties) {
		this.properties = properties;
		this.restClient = RestClient.builder()
			.baseUrl(properties.serverUrl())
			.build();
	}

	@Override
	public String createOrganization(String tenantCode, String organizationName, String domain) {
		String adminToken = obtainAdminAccessToken();
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("name", organizationName);
		payload.put("alias", tenantCode);
		payload.put("enabled", true);
		payload.put("domains", List.of(Map.of("name", domain.toLowerCase(), "verified", true)));

		try {
			ResponseEntity<Void> response = restClient.post()
				.uri("/admin/realms/{realm}/organizations", properties.realm())
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.body(payload)
				.retrieve()
				.toBodilessEntity();

			return extractIdFromLocation(response.getHeaders().getLocation())
				.or(() -> findOrganizationIdByAlias(tenantCode, adminToken))
				.orElseThrow(() -> new ExternalAuthProviderException("Created organization in Keycloak but could not resolve ID"));
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to create Keycloak organization: " + ex.getMessage(), ex);
		}
	}

	@Override
	public void updateOrganizationEnabled(String keycloakOrgId, boolean enabled) {
		if (keycloakOrgId == null || keycloakOrgId.isBlank()) {
			return;
		}
		String adminToken = obtainAdminAccessToken();
		try {
			Map<String, Object> org = restClient.get()
				.uri("/admin/realms/{realm}/organizations/{orgId}", properties.realm(), keycloakOrgId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.retrieve()
				.body(MAP_TYPE);

			if (org == null) {
				return;
			}
			org.put("enabled", enabled);

			restClient.put()
				.uri("/admin/realms/{realm}/organizations/{orgId}", properties.realm(), keycloakOrgId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.body(org)
				.retrieve()
				.toBodilessEntity();
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to update Keycloak organization status: " + ex.getMessage(), ex);
		}
	}

	@Override
	public void addUserToOrganization(String keycloakOrgId, String keycloakUserId) {
		if (keycloakOrgId == null || keycloakOrgId.isBlank() || keycloakUserId == null || keycloakUserId.isBlank()) {
			return;
		}
		String adminToken = obtainAdminAccessToken();
		try {
			restClient.post()
				.uri("/admin/realms/{realm}/organizations/{orgId}/members", properties.realm(), keycloakOrgId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.body(keycloakUserId)
				.retrieve()
				.toBodilessEntity();
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to add user to Keycloak organization: " + ex.getMessage(), ex);
		}
	}

	@Override
	public String createUser(
		String tenantId,
		String keycloakOrgId,
		String username,
		String email,
		String fullName,
		String rawPassword,
		Role role
	) {
		return createUser(tenantId, keycloakOrgId, username, email, fullName, rawPassword, role, true);
	}

	@Override
	public String createUser(
		String tenantId,
		String keycloakOrgId,
		String username,
		String email,
		String fullName,
		String rawPassword,
		Role role,
		boolean emailVerified
	) {
		String adminToken = obtainAdminAccessToken();
		String[] nameParts = splitFullName(fullName);

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("username", username);
		payload.put("email", email);
		payload.put("firstName", nameParts[0]);
		payload.put("lastName", nameParts[1]);
		payload.put("enabled", true);
		payload.put("emailVerified", emailVerified);
		payload.put("attributes", Map.of("tenant_id", List.of(tenantId)));
		payload.put("credentials", List.of(Map.of(
			"type", "password",
			"value", rawPassword,
			"temporary", !emailVerified
		)));

		try {
			ResponseEntity<Void> response = restClient.post()
				.uri("/admin/realms/{realm}/users", properties.realm())
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.body(payload)
				.retrieve()
				.toBodilessEntity();

			String userId = extractIdFromLocation(response.getHeaders().getLocation())
				.or(() -> findUserIdByUsername(username))
				.orElseThrow(() -> new ExternalAuthProviderException("Created user in Keycloak but could not resolve user ID"));

			try {
				ensureRealmRoleAssigned(userId, role);
				if (keycloakOrgId != null && !keycloakOrgId.isBlank()) {
					addUserToOrganization(keycloakOrgId, userId);
				}
				return userId;
			} catch (RuntimeException ex) {
				try {
					deleteUser(userId);
				} catch (RuntimeException cleanupEx) {
					log.warn("Failed to clean up orphaned Keycloak user {}: {}", userId, cleanupEx.getMessage());
				}
				throw ex;
			}
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to create user in Keycloak: " + ex.getMessage(), ex);
		}
	}

	@Override
	public Optional<String> findUserIdByUsername(String username) {
		String adminToken = obtainAdminAccessToken();
		try {
			List<Map<String, Object>> users = restClient.get()
				.uri("/admin/realms/{realm}/users?username={username}&exact=true", properties.realm(), username)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.retrieve()
				.body(LIST_OF_MAPS_TYPE);

			if (users == null || users.isEmpty()) {
				return Optional.empty();
			}
			Object id = users.getFirst().get("id");
			return id instanceof String str ? Optional.of(str) : Optional.empty();
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to query user in Keycloak: " + ex.getMessage(), ex);
		}
	}

	@Override
	public void ensureRealmRoleAssigned(String keycloakUserId, Role role) {
		String adminToken = obtainAdminAccessToken();
		try {
			Map<String, Object> roleRepresentation = restClient.get()
				.uri("/admin/realms/{realm}/roles/{role}", properties.realm(), role.name())
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.retrieve()
				.body(MAP_TYPE);

			if (roleRepresentation == null || roleRepresentation.isEmpty()) {
				throw new ExternalAuthProviderException("Keycloak realm role not found: " + role.name());
			}

			restClient.post()
				.uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", properties.realm(), keycloakUserId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.body(List.of(roleRepresentation))
				.retrieve()
				.toBodilessEntity();
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to assign Keycloak role " + role.name() + ": " + ex.getMessage(), ex);
		}
	}

	@Override
	public void replaceRealmRole(String keycloakUserId, Role previousRole, Role newRole) {
		if (keycloakUserId == null || keycloakUserId.isBlank() || newRole == null || previousRole == newRole) {
			return;
		}
		String adminToken = obtainAdminAccessToken();
		try {
			if (previousRole != null) {
				Map<String, Object> oldRoleRep = restClient.get()
					.uri("/admin/realms/{realm}/roles/{role}", properties.realm(), previousRole.name())
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
					.retrieve()
					.body(MAP_TYPE);

				if (oldRoleRep != null && !oldRoleRep.isEmpty()) {
					restClient.method(org.springframework.http.HttpMethod.DELETE)
						.uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", properties.realm(), keycloakUserId)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.body(List.of(oldRoleRep))
						.retrieve()
						.toBodilessEntity();
				}
			}
			ensureRealmRoleAssigned(keycloakUserId, newRole);
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException(
				"Failed to replace Keycloak role from " + previousRole + " to " + newRole + ": " + ex.getMessage(),
				ex
			);
		}
	}

	@Override
	public void updateUserProfile(String keycloakUserId, String email, String fullName, Boolean enabled) {
		if (keycloakUserId == null || keycloakUserId.isBlank()) {
			return;
		}
		String adminToken = obtainAdminAccessToken();
		try {
			Map<String, Object> user = restClient.get()
				.uri("/admin/realms/{realm}/users/{id}", properties.realm(), keycloakUserId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.retrieve()
				.body(MAP_TYPE);

			if (user == null) {
				return;
			}
			if (email != null && !email.isBlank()) {
				user.put("email", email.trim().toLowerCase());
				user.put("emailVerified", true);
			}
			if (fullName != null && !fullName.isBlank()) {
				String[] nameParts = splitFullName(fullName);
				user.put("firstName", nameParts[0]);
				user.put("lastName", nameParts[1]);
			}
			if (enabled != null) {
				user.put("enabled", enabled);
			}

			restClient.put()
				.uri("/admin/realms/{realm}/users/{id}", properties.realm(), keycloakUserId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.body(user)
				.retrieve()
				.toBodilessEntity();
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to update user profile in Keycloak: " + ex.getMessage(), ex);
		}
	}

	@Override
	public void updateEmailVerified(String keycloakUserId, boolean emailVerified) {
		if (keycloakUserId == null || keycloakUserId.isBlank()) {
			return;
		}
		String adminToken = obtainAdminAccessToken();
		try {
			Map<String, Object> user = restClient.get()
				.uri("/admin/realms/{realm}/users/{id}", properties.realm(), keycloakUserId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.retrieve()
				.body(MAP_TYPE);
			if (user == null) {
				return;
			}
			user.put("emailVerified", emailVerified);
			restClient.put()
				.uri("/admin/realms/{realm}/users/{id}", properties.realm(), keycloakUserId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.body(user)
				.retrieve()
				.toBodilessEntity();
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to update emailVerified in Keycloak: " + ex.getMessage(), ex);
		}
	}

	@Override
	public void resetPassword(String keycloakUserId, String newPassword) {
		if (keycloakUserId == null || keycloakUserId.isBlank()) {
			return;
		}
		String adminToken = obtainAdminAccessToken();
		try {
			restClient.put()
				.uri("/admin/realms/{realm}/users/{id}/reset-password", properties.realm(), keycloakUserId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.body(Map.of(
					"type", "password",
					"value", newPassword,
					"temporary", false
				))
				.retrieve()
				.toBodilessEntity();
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to reset user password in Keycloak: " + ex.getMessage(), ex);
		}
	}

	@Override
	public void updateUserEnabled(String keycloakUserId, boolean enabled) {
		updateUserProfile(keycloakUserId, null, null, enabled);
	}

	@Override
	public void deleteUser(String keycloakUserId) {
		if (keycloakUserId == null || keycloakUserId.isBlank()) {
			return;
		}
		String adminToken = obtainAdminAccessToken();
		try {
			restClient.delete()
				.uri("/admin/realms/{realm}/users/{id}", properties.realm(), keycloakUserId)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.retrieve()
				.toBodilessEntity();
		} catch (HttpClientErrorException.NotFound ignored) {
			log.warn("Keycloak user {} already absent during delete", keycloakUserId);
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to delete user in Keycloak: " + ex.getMessage(), ex);
		}
	}

	@Override
	public KeycloakTokenPayload login(String username, String password) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "password");
		form.add("client_id", properties.clientId());
		form.add("client_secret", properties.clientSecret());
		form.add("username", username);
		form.add("password", password);

		return executeTokenRequest(form, "Invalid username or password");
	}

	@Override
	public KeycloakTokenPayload refresh(String refreshToken) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "refresh_token");
		form.add("client_id", properties.clientId());
		form.add("client_secret", properties.clientSecret());
		form.add("refresh_token", refreshToken);

		return executeTokenRequest(form, "Invalid or expired refresh token");
	}

	@Override
	public void logout(String refreshToken) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("client_id", properties.clientId());
		form.add("client_secret", properties.clientSecret());
		form.add("refresh_token", refreshToken);

		try {
			restClient.post()
				.uri("/realms/{realm}/protocol/openid-connect/logout", properties.realm())
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.body(form)
				.retrieve()
				.toBodilessEntity();
		} catch (HttpClientErrorException ex) {
			throw new UnauthorizedException("Invalid refresh token for logout");
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to logout session from Keycloak: " + ex.getMessage(), ex);
		}
	}

	private Optional<String> findOrganizationIdByAlias(String alias, String adminToken) {
		try {
			List<Map<String, Object>> orgs = restClient.get()
				.uri("/admin/realms/{realm}/organizations?search={alias}", properties.realm(), alias)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
				.retrieve()
				.body(LIST_OF_MAPS_TYPE);

			if (orgs == null) {
				return Optional.empty();
			}
			return orgs.stream()
				.filter(org -> alias.equalsIgnoreCase(String.valueOf(org.get("alias"))))
				.map(org -> String.valueOf(org.get("id")))
				.findFirst();
		} catch (RestClientException ex) {
			return Optional.empty();
		}
	}

	private KeycloakTokenPayload executeTokenRequest(MultiValueMap<String, String> form, String unauthorizedMessage) {
		try {
			Map<String, Object> body = restClient.post()
				.uri("/realms/{realm}/protocol/openid-connect/token", properties.realm())
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.body(form)
				.retrieve()
				.body(MAP_TYPE);

			if (body == null || !body.containsKey("access_token")) {
				throw new ExternalAuthProviderException("Keycloak token response did not include an access_token");
			}

			return new KeycloakTokenPayload(
				String.valueOf(body.get("access_token")),
				body.get("refresh_token") != null ? String.valueOf(body.get("refresh_token")) : null,
				body.get("token_type") != null ? String.valueOf(body.get("token_type")) : "Bearer",
				toLong(body.get("expires_in")),
				toLong(body.get("refresh_expires_in"))
			);
		} catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.BadRequest ex) {
			throw new UnauthorizedException(unauthorizedMessage);
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to communicate with Keycloak token endpoint: " + ex.getMessage(), ex);
		}
	}

	private String obtainAdminAccessToken() {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "password");
		form.add("client_id", properties.adminClientId());
		form.add("username", properties.adminUsername());
		form.add("password", properties.adminPassword());

		try {
			Map<String, Object> body = restClient.post()
				.uri("/realms/{realm}/protocol/openid-connect/token", properties.adminRealm())
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.body(form)
				.retrieve()
				.body(MAP_TYPE);

			if (body == null || !(body.get("access_token") instanceof String token)) {
				throw new ExternalAuthProviderException("Failed to obtain Keycloak admin access token");
			}
			return token;
		} catch (RestClientException ex) {
			throw new ExternalAuthProviderException("Failed to authenticate Keycloak admin client: " + ex.getMessage(), ex);
		}
	}

	private Optional<String> extractIdFromLocation(URI location) {
		if (location == null || location.getPath() == null) {
			return Optional.empty();
		}
		String path = location.getPath();
		int idx = path.lastIndexOf('/');
		if (idx < 0 || idx == path.length() - 1) {
			return Optional.empty();
		}
		return Optional.of(path.substring(idx + 1));
	}

	private String[] splitFullName(String fullName) {
		String trimmed = fullName == null ? "" : fullName.trim();
		if (trimmed.isEmpty()) {
			return new String[]{"User", "Account"};
		}
		int spaceIdx = trimmed.indexOf(' ');
		if (spaceIdx < 0) {
			return new String[]{trimmed, trimmed};
		}
		String first = trimmed.substring(0, spaceIdx).trim();
		String last = trimmed.substring(spaceIdx + 1).trim();
		return new String[]{first, last.isEmpty() ? first : last};
	}

	private long toLong(Object value) {
		return value instanceof Number number ? number.longValue() : 0L;
	}
}
