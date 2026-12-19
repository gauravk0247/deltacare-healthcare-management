package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.dto.request.CreateAdminRequest;
import com.discovery.healthcare.auth.dto.request.UpdateAdminStatusRequest;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.entity.UserAccount;
import com.discovery.healthcare.auth.exception.DuplicateResourceException;
import com.discovery.healthcare.auth.exception.ForbiddenOperationException;
import com.discovery.healthcare.auth.exception.ResourceNotFoundException;
import com.discovery.healthcare.auth.mapper.UserMapper;
import com.discovery.healthcare.auth.repository.TenantRepository;
import com.discovery.healthcare.auth.repository.UserAccountRepository;
import com.discovery.healthcare.auth.service.AdminManagementService;
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import com.discovery.healthcare.auth.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Multi-tenant service implementation for managing organization users across PostgreSQL and Keycloak.
 */
@Service
@RequiredArgsConstructor
public class AdminManagementServiceImpl implements AdminManagementService {

	private final UserAccountRepository userAccountRepository;
	private final TenantRepository tenantRepository;
	private final KeycloakIdentityService keycloakIdentityService;
	private final PasswordEncoder passwordEncoder;
	private final UserMapper userMapper;

	@Override
	@Transactional
	public UserResponse createUser(CreateAdminRequest request, Authentication actor) {
		Role targetRole = request.role() != null ? request.role() : Role.ADMIN;
		if (targetRole.isPlatformScoped()) {
			throw new ForbiddenOperationException("Cannot create additional SUPER_ADMIN accounts");
		}

		boolean isSuperAdmin = hasRole(actor, Role.SUPER_ADMIN);
		String targetTenant = resolveTargetTenant(request.tenantId(), isSuperAdmin);

		Tenant tenant = null;
		if (!TenantContext.PLATFORM_TENANT_ID.equals(targetTenant)) {
			tenant = tenantRepository.findByTenantCodeIgnoreCase(targetTenant)
				.orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + targetTenant));
			if (!tenant.isActive()) {
				throw new ForbiddenOperationException("Cannot provision users for inactive tenant: " + targetTenant);
			}
		}

		UserAccount actorAccount = TenantContext.executeInTenant(
			isSuperAdmin ? TenantContext.PLATFORM_TENANT_ID : TenantContext.getTenantId(),
			() -> userAccountRepository.findByUsernameIgnoreCase(actor.getName())
				.orElseThrow(() -> new ResourceNotFoundException("Acting user not found: " + actor.getName()))
		);

		String keycloakOrgId = tenant != null ? tenant.getKeycloakOrgId() : null;

		return TenantContext.executeInTenant(targetTenant, () -> {
			String username = request.username().trim();
			String email = request.email().trim().toLowerCase();

			if (userAccountRepository.existsByUsernameIgnoreCase(username)) {
				throw new DuplicateResourceException("Username already exists in tenant: " + username);
			}
			if (userAccountRepository.existsByEmailIgnoreCase(email)) {
				throw new DuplicateResourceException("Email already exists in tenant: " + email);
			}

			String keycloakUserId = keycloakIdentityService.createUser(
				targetTenant,
				keycloakOrgId,
				username,
				email,
				request.fullName().trim(),
				request.password(),
				targetRole
			);

			try {
				UserAccount newAccount = UserAccount.builder()
					.tenantId(targetTenant)
					.keycloakUserId(keycloakUserId)
					.username(username)
					.email(email)
					.passwordHash(passwordEncoder.encode(request.password()))
					.fullName(request.fullName().trim())
					.role(targetRole)
					.enabled(true)
					.createdBy(actorAccount.getId())
					.build();

				UserAccount saved = userAccountRepository.save(newAccount);
				return userMapper.toResponse(saved);
			} catch (RuntimeException ex) {
				keycloakIdentityService.deleteUser(keycloakUserId);
				throw ex;
			}
		});
	}

	@Override
	@Transactional(readOnly = true)
	public List<UserResponse> listUsers(String tenantId, Authentication actor) {
		String targetTenant = resolveTargetTenant(tenantId, hasRole(actor, Role.SUPER_ADMIN));
		return TenantContext.executeInTenant(targetTenant, () ->
			userAccountRepository.findAllByOrderByCreatedAtDesc()
				.stream()
				.map(userMapper::toResponse)
				.toList()
		);
	}

	@Override
	@Transactional(readOnly = true)
	public UserResponse getUserById(UUID id, String tenantId, Authentication actor) {
		String targetTenant = resolveTargetTenant(tenantId, hasRole(actor, Role.SUPER_ADMIN));
		return TenantContext.executeInTenant(targetTenant, () -> {
			UserAccount account = userAccountRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
			return userMapper.toResponse(account);
		});
	}

	@Override
	@Transactional
	public UserResponse updateUserStatus(UUID id, UpdateAdminStatusRequest request, String tenantId, Authentication actor) {
		String targetTenant = resolveTargetTenant(tenantId, hasRole(actor, Role.SUPER_ADMIN));
		return TenantContext.executeInTenant(targetTenant, () -> {
			UserAccount target = userAccountRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));

			if (target.getRole() == Role.SUPER_ADMIN) {
				throw new ForbiddenOperationException("The singleton SUPER_ADMIN account cannot be modified");
			}
			if (target.getUsername().equalsIgnoreCase(actor.getName()) && !request.enabled()) {
				throw new ForbiddenOperationException("You cannot disable your own account");
			}

			boolean enabled = request.enabled();
			keycloakIdentityService.updateUserEnabled(target.getKeycloakUserId(), enabled);
			target.setEnabled(enabled);

			return userMapper.toResponse(userAccountRepository.save(target));
		});
	}

	@Override
	@Transactional
	public void deleteUser(UUID id, String tenantId, Authentication actor) {
		String targetTenant = resolveTargetTenant(tenantId, hasRole(actor, Role.SUPER_ADMIN));
		TenantContext.runInTenant(targetTenant, () -> {
			UserAccount target = userAccountRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));

			if (target.getRole() == Role.SUPER_ADMIN) {
				throw new ForbiddenOperationException("The singleton SUPER_ADMIN account cannot be deleted");
			}
			if (target.getUsername().equalsIgnoreCase(actor.getName())) {
				throw new ForbiddenOperationException("You cannot delete your own account");
			}

			keycloakIdentityService.deleteUser(target.getKeycloakUserId());
			userAccountRepository.delete(target);
		});
	}

	private String resolveTargetTenant(String requestedTenant, boolean isSuperAdmin) {
		String currentTenant = TenantContext.getTenantId();
		if (requestedTenant != null && !requestedTenant.isBlank()) {
			String normalized = TenantContext.normalize(requestedTenant);
			if (!isSuperAdmin && !normalized.equals(currentTenant)) {
				throw new ForbiddenOperationException("Organization admin cannot access another tenant: " + requestedTenant);
			}
			return normalized;
		}
		return currentTenant;
	}

	private boolean hasRole(Authentication authentication, Role role) {
		if (authentication == null) {
			return false;
		}
		String expected = role.authority();
		return authentication.getAuthorities().stream()
			.anyMatch(auth -> expected.equals(auth.getAuthority()));
	}
}
