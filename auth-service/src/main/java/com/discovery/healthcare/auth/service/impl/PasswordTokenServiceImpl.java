package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.client.AdminBootstrapClient;
import com.discovery.healthcare.auth.client.feign.AdminPublicBrandingFeignClient;
import com.discovery.healthcare.auth.config.MailProperties;
import com.discovery.healthcare.auth.entity.PasswordActionToken;
import com.discovery.healthcare.auth.entity.PasswordActionType;
import com.discovery.healthcare.auth.entity.PortalType;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.entity.UserAccount;
import com.discovery.healthcare.auth.repository.PasswordActionTokenRepository;
import com.discovery.healthcare.auth.repository.TenantRepository;
import com.discovery.healthcare.auth.service.EmailService;
import com.discovery.healthcare.auth.service.PasswordTokenService;
import com.discovery.healthcare.auth.tenant.TenantContext;
import com.discovery.healthcare.auth.util.PasswordGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PasswordTokenServiceImpl implements PasswordTokenService {

	private final PasswordActionTokenRepository tokenRepository;
	private final TenantRepository tenantRepository;
	private final AdminBootstrapClient adminBootstrapClient;
	private final EmailService emailService;
	private final MailProperties mailProperties;

	@Override
	@Transactional
	public IssuedToken issueToken(UserAccount user, PasswordActionType actionType, PortalType portalType) {
		Instant now = Instant.now();
		tokenRepository.invalidateOpenTokensByUserAndType(user.getId(), actionType, now);

		PortalType effectivePortal = portalType != null ? portalType : resolvePortalForRole(user.getRole());
		String rawToken = PasswordGenerator.generateActionToken();
		String tokenHash = PasswordGenerator.sha256Hex(rawToken);

		Instant expiresAt = switch (actionType) {
			case SET_PASSWORD -> now.plus(Math.max(mailProperties.inviteTokenTtlHours(), 1), ChronoUnit.HOURS);
			case RESET_PASSWORD -> now.plus(Math.max(mailProperties.resetTokenTtlMinutes(), 5), ChronoUnit.MINUTES);
		};

		PasswordActionToken entity = PasswordActionToken.builder()
			.tenantId(user.getTenantId())
			.userId(user.getId())
			.tokenHash(tokenHash)
			.actionType(actionType)
			.portalType(effectivePortal)
			.expiresAt(expiresAt)
			.createdAt(now)
			.build();
		tokenRepository.save(entity);

		String path = actionType == PasswordActionType.SET_PASSWORD ? "/set-password" : "/reset-password";
		String encodedToken = URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
		String actionUrl = buildPortalUrl(user.getTenantId(), effectivePortal, path) + "?token=" + encodedToken;

		return new IssuedToken(rawToken, expiresAt, effectivePortal, actionUrl);
	}

	@Override
	@Transactional
	public boolean sendSetPasswordInvite(UserAccount user) {
		PortalType portalType = resolvePortalForRole(user.getRole());
		IssuedToken issued = issueToken(user, PasswordActionType.SET_PASSWORD, portalType);
		String orgName = resolveOrganizationName(user.getTenantId());
		return emailService.sendSetPasswordInvite(
			user.getEmail(),
			user.getFullName(),
			user.getUsername(),
			orgName,
			user.getTenantId(),
			user.getRole(),
			issued.portalType(),
			issued.actionUrl(),
			Math.max(mailProperties.inviteTokenTtlHours(), 1)
		);
	}

	@Override
	@Transactional
	public boolean sendPasswordReset(UserAccount user, PortalType requestedPortal) {
		PortalType portalType = requestedPortal != null ? requestedPortal : resolvePortalForRole(user.getRole());
		IssuedToken issued = issueToken(user, PasswordActionType.RESET_PASSWORD, portalType);
		String orgName = resolveOrganizationName(user.getTenantId());
		return emailService.sendPasswordResetEmail(
			user.getEmail(),
			user.getFullName(),
			orgName,
			issued.portalType(),
			issued.actionUrl(),
			Math.max(mailProperties.resetTokenTtlMinutes(), 5)
		);
	}

	@Override
	public boolean sendPasswordChangedConfirmation(UserAccount user, PortalType portalType) {
		PortalType effectivePortal = portalType != null ? portalType : resolvePortalForRole(user.getRole());
		String orgName = resolveOrganizationName(user.getTenantId());
		String loginUrl = buildPortalUrl(user.getTenantId(), effectivePortal, "/login");
		return emailService.sendPasswordChangedEmail(
			user.getEmail(),
			user.getFullName(),
			orgName,
			effectivePortal,
			loginUrl
		);
	}

	@Override
	public PortalType resolvePortalForRole(Role role) {
		if (role == null) {
			return PortalType.PATIENT;
		}
		return switch (role) {
			case SUPER_ADMIN, ADMIN -> PortalType.ADMIN;
			case PROVIDER, NURSE, STAFF, RECEPTIONIST, BILLING_SPECIALIST -> PortalType.PROVIDER;
			case PATIENT -> PortalType.PATIENT;
		};
	}

	@Override
	public String resolvePortalBaseUrl(String tenantCode, PortalType portalType) {
		if (mailProperties.useBrandingPortalUrl() && tenantCode != null && !TenantContext.PLATFORM_TENANT_ID.equals(tenantCode)) {
			Optional<AdminPublicBrandingFeignClient.PortalBrandingSnapshot> portalOpt =
				adminBootstrapClient.resolvePortal(portalType, tenantCode);
			if (portalOpt.isPresent() && portalOpt.get().portalUrl() != null && !portalOpt.get().portalUrl().isBlank()) {
				return stripTrailingSlash(portalOpt.get().portalUrl().trim());
			}
		}
		String fallbackBase = (mailProperties.defaultPortalBaseUrl() != null && !mailProperties.defaultPortalBaseUrl().isBlank())
			? stripTrailingSlash(mailProperties.defaultPortalBaseUrl().trim())
			: "http://localhost:3000";
		String portalSlug = portalType.name().toLowerCase();
		return fallbackBase + "/" + portalSlug;
	}

	private String buildPortalUrl(String tenantCode, PortalType portalType, String path) {
		return resolvePortalBaseUrl(tenantCode, portalType) + path;
	}

	private String resolveOrganizationName(String tenantCode) {
		if (tenantCode == null || TenantContext.PLATFORM_TENANT_ID.equals(tenantCode)) {
			return "DeltaCare Platform";
		}
		return tenantRepository.findByTenantCodeIgnoreCase(tenantCode)
			.map(Tenant::getOrganizationName)
			.orElse(tenantCode);
	}

	private String stripTrailingSlash(String url) {
		return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
	}
}
