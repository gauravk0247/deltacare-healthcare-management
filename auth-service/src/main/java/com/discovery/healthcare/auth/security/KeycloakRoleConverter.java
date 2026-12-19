package com.discovery.healthcare.auth.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Converts Keycloak {@code realm_access.roles} claims into Spring Security {@code ROLE_*} authorities.
 */
public class KeycloakRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

	@Override
	@SuppressWarnings("unchecked")
	public Collection<GrantedAuthority> convert(Jwt jwt) {
		Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
		if (realmAccess == null) {
			return Collections.emptyList();
		}

		Object rolesObj = realmAccess.get("roles");
		if (!(rolesObj instanceof List<?> roles)) {
			return Collections.emptyList();
		}

		return roles.stream()
			.filter(String.class::isInstance)
			.map(String.class::cast)
			.map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
			.collect(Collectors.toUnmodifiableSet());
	}
}
