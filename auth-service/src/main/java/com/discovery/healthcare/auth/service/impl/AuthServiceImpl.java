package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.dto.request.LoginRequest;
import com.discovery.healthcare.auth.dto.request.RefreshTokenRequest;
import com.discovery.healthcare.auth.dto.response.AuthTokenResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.entity.UserAccount;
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

/**
 * Multi-tenant implementation of {@link AuthService} combining PostgreSQL tenant-isolated
 * user state with Keycloak OIDC tokens.
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

	private final UserAccountRepository userAccountRepository;
	private final TenantRepository tenantRepository;
	private final TenantTransactionExecutor tenantTx;
	private final KeycloakIdentityService keycloakIdentityService;
	private final PasswordEncoder passwordEncoder;
	private final JwtDecoder jwtDecoder;
	private final UserMapper userMapper;

	@Override
	public AuthTokenResponse login(LoginRequest request) {
		String targetTenant = (request.tenantId() != null && !request.tenantId().isBlank())
			? TenantContext.normalize(request.tenantId())
			: TenantContext.getTenantId();

		verifyTenantActive(targetTenant);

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

			KeycloakIdentityService.KeycloakTokenPayload tokens =
				keycloakIdentityService.login(account.getUsername(), request.password());

			return toAuthTokenResponse(tokens, account);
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
