package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.client.AdminBootstrapClient;
import com.discovery.healthcare.auth.client.feign.AdminPublicBrandingFeignClient;
import com.discovery.healthcare.auth.config.KeycloakProperties;
import com.discovery.healthcare.auth.dto.request.LoginRequest;
import com.discovery.healthcare.auth.dto.request.PatientRegistrationRequest;
import com.discovery.healthcare.auth.dto.request.RefreshTokenRequest;
import com.discovery.healthcare.auth.dto.response.AuthTokenResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.entity.PortalType;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.entity.UserAccount;
import com.discovery.healthcare.auth.exception.DuplicateResourceException;
import com.discovery.healthcare.auth.exception.ForbiddenOperationException;
import com.discovery.healthcare.auth.exception.ResourceNotFoundException;
import com.discovery.healthcare.auth.exception.UnauthorizedException;
import com.discovery.healthcare.auth.mapper.UserMapper;
import com.discovery.healthcare.auth.repository.TenantRepository;
import com.discovery.healthcare.auth.repository.UserAccountRepository;
import com.discovery.healthcare.auth.service.AuthService;
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import com.discovery.healthcare.auth.tenant.TenantContext;
import com.discovery.healthcare.auth.tenant.TenantTransactionExecutor;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

/**
 * Multi-tenant implementation of {@link AuthService} combining PostgreSQL tenant-isolated
 * user state with Keycloak OIDC tokens and white-label portal validation.
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

	private final UserAccountRepository userAccountRepository;
	private final TenantRepository tenantRepository;
	private final TenantTransactionExecutor tenantTx;
	private final KeycloakIdentityService keycloakIdentityService;
	private final KeycloakProperties keycloakProperties;
	private final AdminBootstrapClient adminBootstrapClient;
	private final PasswordEncoder passwordEncoder;
	private final JwtDecoder jwtDecoder;
	private final UserMapper userMapper;

	@Override
	public AuthTokenResponse login(LoginRequest request) {
		String targetTenant = resolveTenantCode(request.tenantId(), request.domain());

		verifyTenantActive(targetTenant);

		if (request.portalType() != null && !TenantContext.PLATFORM_TENANT_ID.equals(targetTenant)) {
			verifyPortalEnabled(request.portalType(), targetTenant);
		}

		return tenantTx.read(targetTenant, () -> {
			String identifier = request.usernameOrEmail().trim();
			UserAccount account = userAccountRepository
				.findActiveByUsernameOrEmail(identifier, identifier)
				.orElseThrow(() -> new UnauthorizedException("Invalid username/email or password"));

			if (!account.isEnabled()) {
				throw new ForbiddenOperationException("User account is disabled");
			}

			if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
				throw new UnauthorizedException("Invalid username/email or password");
			}

			if (request.portalType() != null && !request.portalType().allowsRole(account.getRole())) {
				throw new ForbiddenOperationException(
					"Role " + account.getRole() + " is not permitted to sign in to the " + request.portalType() + " portal"
				);
			}

			KeycloakIdentityService.KeycloakTokenPayload tokens =
				keycloakIdentityService.login(account.getUsername(), request.password());

			return toAuthTokenResponse(tokens, account);
		});
	}

	@Override
	public UserResponse registerPatient(PatientRegistrationRequest request) {
		String targetTenant = resolveTenantCode(request.tenantId(), request.domain());
		if (TenantContext.PLATFORM_TENANT_ID.equals(targetTenant)) {
			throw new ForbiddenOperationException("Patient self-registration requires a hospital tenant");
		}

		Tenant tenant = tenantRepository.findByTenantCodeIgnoreCase(targetTenant)
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + targetTenant));
		if (!tenant.isActive()) {
			throw new ForbiddenOperationException("Healthcare organization tenant is inactive: " + targetTenant);
		}

		Optional<AdminPublicBrandingFeignClient.PortalBrandingSnapshot> portalOpt =
			adminBootstrapClient.resolvePortal(PortalType.PATIENT, targetTenant);
		if (portalOpt.isPresent()) {
			AdminPublicBrandingFeignClient.PortalBrandingSnapshot snapshot = portalOpt.get();
			if (!snapshot.portalEnabled()) {
				throw new ForbiddenOperationException("Patient portal is disabled for tenant: " + targetTenant);
			}
			if (snapshot.portal() != null && !snapshot.portal().allowSelfRegistration()) {
				throw new ForbiddenOperationException("Patient self-registration is disabled for tenant: " + targetTenant);
			}
		}

		return tenantTx.write(targetTenant, () -> {
			String username = request.username().trim();
			String email = request.email().trim().toLowerCase(Locale.ROOT);
			String fullName = request.fullName().trim();

			if (userAccountRepository.existsByUsernameIgnoreCase(username)) {
				throw new DuplicateResourceException("Username already exists in tenant: " + username);
			}
			if (userAccountRepository.existsByEmailIgnoreCase(email)) {
				throw new DuplicateResourceException("Email already exists in tenant: " + email);
			}

			String keycloakUserId = null;
			if (keycloakProperties.enabled()) {
				keycloakUserId = keycloakIdentityService.createUser(
					targetTenant,
					tenant.getKeycloakOrgId(),
					username,
					email,
					fullName,
					request.password(),
					Role.PATIENT
				);
			}

			try {
				UserAccount account = UserAccount.builder()
					.tenantId(targetTenant)
					.keycloakUserId(keycloakUserId)
					.username(username)
					.email(email)
					.passwordHash(passwordEncoder.encode(request.password()))
					.fullName(fullName)
					.role(Role.PATIENT)
					.enabled(true)
					.build();
				return userMapper.toResponse(userAccountRepository.save(account));
			} catch (RuntimeException ex) {
				if (keycloakProperties.enabled() && keycloakUserId != null) {
					keycloakIdentityService.deleteUser(keycloakUserId);
				}
				throw ex;
			}
		});
	}

	@Override
	public AuthTokenResponse refresh(RefreshTokenRequest request) {
		KeycloakIdentityService.KeycloakTokenPayload tokens =
			keycloakIdentityService.refresh(request.refreshToken());

		Jwt jwt = jwtDecoder.decode(tokens.accessToken());
		String username = jwt.getClaimAsString("preferred_username");
		if (username == null || username.isBlank()) {
			throw new UnauthorizedException("Access token missing preferred_username claim");
		}

		String claimTenant = jwt.getClaimAsString("tenant_id");
		String targetTenant = (claimTenant != null && !claimTenant.isBlank())
			? TenantContext.normalize(claimTenant)
			: TenantContext.getTenantId();

		verifyTenantActive(targetTenant);

		return tenantTx.read(targetTenant, () -> {
			UserAccount account = userAccountRepository.findByUsernameIgnoreCaseAndDeletedFalse(username)
				.orElseThrow(() -> new ResourceNotFoundException("User account not found: " + username));

			if (!account.isEnabled()) {
				throw new ForbiddenOperationException("User account is disabled");
			}

			return toAuthTokenResponse(tokens, account);
		});
	}

	@Override
	public void logout(RefreshTokenRequest request) {
		keycloakIdentityService.logout(request.refreshToken());
	}

	@Override
	@Transactional(readOnly = true)
	public UserResponse getCurrentUser(String username) {
		UserAccount account = userAccountRepository.findByUsernameIgnoreCaseAndDeletedFalse(username)
			.orElseThrow(() -> new ResourceNotFoundException("User account not found: " + username));
		return userMapper.toResponse(account);
	}

	private String resolveTenantCode(String tenantId, String domain) {
		if (tenantId != null && !tenantId.isBlank()) {
			return TenantContext.normalize(tenantId);
		}
		if (domain != null && !domain.isBlank()) {
			String normalizedDomain = domain.trim().toLowerCase(Locale.ROOT);
			Tenant tenant = tenantRepository.findByDomainIgnoreCase(normalizedDomain)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant not found for domain: " + normalizedDomain));
			return TenantContext.normalize(tenant.getTenantCode());
		}
		return TenantContext.getTenantId();
	}

	private void verifyTenantActive(String tenantId) {
		if (TenantContext.PLATFORM_TENANT_ID.equals(tenantId)) {
			return;
		}
		Tenant tenant = tenantRepository.findByTenantCodeIgnoreCase(tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + tenantId));
		if (!tenant.isActive()) {
			throw new ForbiddenOperationException("Healthcare organization tenant is inactive: " + tenantId);
		}
	}

	private void verifyPortalEnabled(PortalType portalType, String tenantCode) {
		adminBootstrapClient.resolvePortal(portalType, tenantCode).ifPresent(snapshot -> {
			if (!snapshot.portalEnabled()) {
				throw new ForbiddenOperationException(
					portalType + " portal is currently disabled for tenant: " + tenantCode
				);
			}
		});
	}

	private AuthTokenResponse toAuthTokenResponse(
		KeycloakIdentityService.KeycloakTokenPayload tokens,
		UserAccount account
	) {
		return new AuthTokenResponse(
			tokens.accessToken(),
			tokens.refreshToken(),
			tokens.tokenType(),
			tokens.expiresIn(),
			tokens.refreshExpiresIn(),
			userMapper.toResponse(account)
		);
	}
}
