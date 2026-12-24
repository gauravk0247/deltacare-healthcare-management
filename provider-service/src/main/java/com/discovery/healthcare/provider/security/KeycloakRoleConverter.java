package com.discovery.healthcare.provider.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Extracts Keycloak {@code realm_access.roles} into Spring Security {@code ROLE_*} authorities.
 */
public class KeycloakRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

	@Override
	@SuppressWarnings("unchecked")
	public Collection<GrantedAuthority> convert(Jwt jwt) {
		Map<String, Object> realmAccess = jwt.getClaim("realm_access");
		if (realmAccess == null || realmAccess.get("roles") == null) {
			return Collections.emptyList();
		}
		Collection<String> roles = (Collection<String>) realmAccess.get("roles");
		return roles.stream()
			.map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role.toUpperCase())
			.map(SimpleGrantedAuthority::new)
			.collect(Collectors.toSet());
	}
}
