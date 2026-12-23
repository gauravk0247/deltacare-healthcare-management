package com.discovery.healthcare.admin.mapper;

import com.discovery.healthcare.admin.dto.request.UpsertPortalConfigRequest;
import com.discovery.healthcare.admin.dto.response.TenantPortalConfigResponse;
import com.discovery.healthcare.admin.entity.PortalType;
import com.discovery.healthcare.admin.entity.TenantPortalConfig;
import com.discovery.healthcare.admin.entity.TenantRecord;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Standard mapper translating between {@link TenantPortalConfig} entities and DTOs.
 */
@Component
public class TenantPortalConfigMapper {

	public TenantPortalConfig toEntity(
		UpsertPortalConfigRequest request,
		TenantRecord tenant,
		PortalType portalType
	) {
		return TenantPortalConfig.builder()
			.tenantId(tenant.getId())
			.tenantCode(tenant.getTenantCode())
			.portalType(portalType)
			.enabled(request.enabled() == null || request.enabled())
			.portalTitle(trimOrNull(request.portalTitle()))
			.subdomain(normalizeLowerOrNull(request.subdomain()))
			.portalUrl(trimOrNull(request.portalUrl()))
			.allowSelfRegistration(Boolean.TRUE.equals(request.allowSelfRegistration()))
			.mfaRequired(Boolean.TRUE.equals(request.mfaRequired()))
			.ssoEnabled(Boolean.TRUE.equals(request.ssoEnabled()))
			.sessionTimeoutMinutes(request.sessionTimeoutMinutes() != null ? request.sessionTimeoutMinutes() : 30)
			.enabledModules(joinModules(request.enabledModules()))
			.customCssUrl(trimOrNull(request.customCssUrl()))
			.welcomeMessage(trimOrNull(request.welcomeMessage()))
			.build();
	}

	public void updateEntity(TenantPortalConfig entity, UpsertPortalConfigRequest request) {
		if (request.enabled() != null) {
			entity.setEnabled(request.enabled());
		}
		if (request.portalTitle() != null) {
			entity.setPortalTitle(trimOrNull(request.portalTitle()));
		}
		if (request.subdomain() != null) {
			entity.setSubdomain(normalizeLowerOrNull(request.subdomain()));
		}
		if (request.portalUrl() != null) {
			entity.setPortalUrl(trimOrNull(request.portalUrl()));
		}
		if (request.allowSelfRegistration() != null) {
			entity.setAllowSelfRegistration(request.allowSelfRegistration());
		}
		if (request.mfaRequired() != null) {
			entity.setMfaRequired(request.mfaRequired());
		}
		if (request.ssoEnabled() != null) {
			entity.setSsoEnabled(request.ssoEnabled());
		}
		if (request.sessionTimeoutMinutes() != null) {
			entity.setSessionTimeoutMinutes(request.sessionTimeoutMinutes());
		}
		if (request.enabledModules() != null) {
			entity.setEnabledModules(joinModules(request.enabledModules()));
		}
		if (request.customCssUrl() != null) {
			entity.setCustomCssUrl(trimOrNull(request.customCssUrl()));
		}
		if (request.welcomeMessage() != null) {
			entity.setWelcomeMessage(trimOrNull(request.welcomeMessage()));
		}
	}

	public TenantPortalConfigResponse toDto(TenantPortalConfig entity) {
		return new TenantPortalConfigResponse(
			entity.getId(),
			entity.getTenantId(),
			entity.getTenantCode(),
			entity.getPortalType(),
			entity.isEnabled(),
			entity.getPortalTitle(),
			entity.getSubdomain(),
			entity.getPortalUrl(),
			entity.isAllowSelfRegistration(),
			entity.isMfaRequired(),
			entity.isSsoEnabled(),
			entity.getSessionTimeoutMinutes(),
			splitModules(entity.getEnabledModules()),
			entity.getCustomCssUrl(),
			entity.getWelcomeMessage(),
			entity.getCreatedAt(),
			entity.getUpdatedAt()
		);
	}

	private String joinModules(List<String> modules) {
		if (modules == null || modules.isEmpty()) {
			return null;
		}
		return modules.stream()
			.filter(m -> m != null && !m.isBlank())
			.map(m -> m.trim().toUpperCase(Locale.ROOT))
			.distinct()
			.collect(Collectors.joining(","));
	}

	private List<String> splitModules(String raw) {
		if (raw == null || raw.isBlank()) {
			return Collections.emptyList();
		}
		return Arrays.stream(raw.split(","))
			.map(String::trim)
			.filter(s -> !s.isEmpty())
			.toList();
	}

	private String trimOrNull(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

	private String normalizeLowerOrNull(String value) {
		String trimmed = trimOrNull(value);
		return trimmed == null ? null : trimmed.toLowerCase(Locale.ROOT);
	}
}
