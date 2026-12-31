package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.config.KeycloakProperties;
import com.discovery.healthcare.auth.dto.request.CreateAdminAccountRequest;
import com.discovery.healthcare.auth.dto.request.CreateAdminRequest;
import com.discovery.healthcare.auth.dto.request.CreatePatientAccountRequest;
import com.discovery.healthcare.auth.dto.request.PatchAdminRequest;
import com.discovery.healthcare.auth.dto.request.PatchUserRequest;
import com.discovery.healthcare.auth.dto.request.ResetPasswordRequest;
import com.discovery.healthcare.auth.dto.request.UpdateAdminRequest;
import com.discovery.healthcare.auth.dto.request.UpdateAdminStatusRequest;
import com.discovery.healthcare.auth.dto.request.UpdateUserRequest;
import com.discovery.healthcare.auth.dto.response.InviteActionResponse;
import com.discovery.healthcare.auth.dto.response.PageResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.entity.PortalType;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.entity.UserAccount;
import com.discovery.healthcare.auth.exception.DuplicateResourceException;
import com.discovery.healthcare.auth.exception.ForbiddenOperationException;
import com.discovery.healthcare.auth.exception.ResourceNotFoundException;
import com.discovery.healthcare.auth.mapper.UserMapper;
import com.discovery.healthcare.auth.repository.AdminQueryRepository;
import com.discovery.healthcare.auth.repository.PasswordActionTokenRepository;
import com.discovery.healthcare.auth.repository.TenantRepository;
import com.discovery.healthcare.auth.repository.UserAccountRepository;
import com.discovery.healthcare.auth.service.AdminManagementService;
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import com.discovery.healthcare.auth.service.PasswordTokenService;
import com.discovery.healthcare.auth.tenant.TenantContext;
import com.discovery.healthcare.auth.tenant.TenantTransactionExecutor;
import com.discovery.healthcare.auth.util.PasswordGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Multi-tenant service implementation for managing organization users and administrators
 * across PostgreSQL and Keycloak.
 */
@Service
@RequiredArgsConstructor
public class AdminManagementServiceImpl implements AdminManagementService {

	private static final Set<Role> ADMIN_READ_ROLES = Set.of(Role.ADMIN, Role.SUPER_ADMIN);
	private static final Set<Role> MANAGED_ADMIN_ROLES = Set.of(Role.ADMIN);

	private final UserAccountRepository userAccountRepository;
	private final TenantRepository tenantRepository;
	private final AdminQueryRepository adminQueryRepository;
	private final PasswordActionTokenRepository passwordActionTokenRepository;
	private final TenantTransactionExecutor tenantTx;
	private final KeycloakIdentityService keycloakIdentityService;
	private final KeycloakProperties keycloakProperties;
	private final PasswordTokenService passwordTokenService;
	private final PasswordEncoder passwordEncoder;
	private final UserMapper userMapper;

	// ---- General user management ----

	@Override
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

		String actorTenant = isSuperAdmin ? TenantContext.PLATFORM_TENANT_ID : TenantContext.getTenantId();
		UserAccount actorAccount = tenantTx.read(actorTenant, () ->
			userAccountRepository.findByUsernameIgnoreCaseAndDeletedFalse(actor.getName())
				.orElseThrow(() -> new ResourceNotFoundException("Acting user not found: " + actor.getName()))
		);

		String keycloakOrgId = tenant != null ? tenant.getKeycloakOrgId() : null;
		boolean hasExplicitPassword = request.password() != null && !request.password().isBlank();
		boolean sendInvite = request.sendInviteEmail() != null ? request.sendInviteEmail() : !hasExplicitPassword;
		String rawPassword = hasExplicitPassword ? request.password() : PasswordGenerator.generatePlaceholderPassword();
		boolean passwordSet = hasExplicitPassword;
		boolean emailVerified = hasExplicitPassword;

		UserAccount savedAccount = tenantTx.write(targetTenant, () -> {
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
				keycloakUserId = emailVerified
					? keycloakIdentityService.createUser(
						targetTenant,
						keycloakOrgId,
						username,
						email,
						fullName,
						rawPassword,
						targetRole
					)
					: keycloakIdentityService.createUser(
						targetTenant,
						keycloakOrgId,
						username,
						email,
						fullName,
						rawPassword,
						targetRole,
						false
					);
			}

			try {
				UserAccount newAccount = UserAccount.builder()
					.tenantId(targetTenant)
					.keycloakUserId(keycloakUserId)
					.username(username)
					.email(email)
					.passwordHash(passwordEncoder.encode(rawPassword))
					.fullName(fullName)
					.role(targetRole)
					.enabled(true)
					.passwordSet(passwordSet)
					.emailVerified(emailVerified)
					.createdBy(actorAccount.getId())
					.build();

				return userAccountRepository.save(newAccount);
			} catch (RuntimeException ex) {
				if (keycloakProperties.enabled() && keycloakUserId != null) {
					keycloakIdentityService.deleteUser(keycloakUserId);
				}
				throw ex;
			}
		});

		if (sendInvite && savedAccount != null) {
			boolean sent = tenantTx.write(targetTenant, () -> passwordTokenService.sendSetPasswordInvite(savedAccount));
			if (Boolean.TRUE.equals(sent)) {
				Instant inviteNow = Instant.now();
				UserAccount updated = tenantTx.write(targetTenant, () -> {
					savedAccount.setInviteSentAt(inviteNow);
					return userAccountRepository.save(savedAccount);
				});
				return userMapper.toResponse(updated);
			}
		}

		return userMapper.toResponse(savedAccount);
	}

	@Override
	public List<UserResponse> listUsers(String tenantId, Authentication actor) {
		return listUsers(tenantId, null, null, null, actor);
	}

	@Override
	public List<UserResponse> listUsers(String tenantId, Role role, Boolean enabled, String search, Authentication actor) {
		return listUsers(tenantId, role, enabled, search, false, actor);
	}

	@Override
	public List<UserResponse> listUsers(
		String tenantId,
		Role role,
		Boolean enabled,
		String search,
		boolean includeDeleted,
		Authentication actor
	) {
		String targetTenant = resolveTargetTenant(tenantId, hasRole(actor, Role.SUPER_ADMIN));
		String searchNormalized = (search != null && !search.isBlank()) ? search.trim().toLowerCase(Locale.ROOT) : null;

		return tenantTx.read(targetTenant, () -> {
			List<UserAccount> accounts = includeDeleted
				? userAccountRepository.findAllByOrderByCreatedAtDesc()
				: userAccountRepository.findAllByDeletedFalseOrderByCreatedAtDesc();
			return accounts.stream()
				.filter(user -> role == null || user.getRole() == role)
				.filter(user -> enabled == null || user.isEnabled() == enabled)
				.filter(user -> searchNormalized == null || matchesSearch(user, searchNormalized))
				.map(userMapper::toResponse)
				.toList();
		});
	}

	@Override
	public UserResponse getUserById(UUID id, String tenantId, Authentication actor) {
		boolean isSuperAdmin = hasRole(actor, Role.SUPER_ADMIN);
		String targetTenant = resolveTargetTenantForLookup(id, tenantId, isSuperAdmin, "User not found: " + id);
		return tenantTx.read(targetTenant, () -> {
			UserAccount account = userAccountRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
			return userMapper.toResponse(account);
		});
	}

	@Override
	public UserResponse updateUser(UUID id, UpdateUserRequest request, String tenantId, Authentication actor) {
		PatchUserRequest patch = new PatchUserRequest(
			request.email(),
			request.fullName(),
			request.role(),
			request.enabled()
		);
		return applyUserUpdate(id, patch, tenantId, actor, false);
	}

	@Override
	public UserResponse patchUser(UUID id, PatchUserRequest request, String tenantId, Authentication actor) {
		return applyUserUpdate(id, request, tenantId, actor, false);
	}

	@Override
	public UserResponse updateUserStatus(UUID id, UpdateAdminStatusRequest request, String tenantId, Authentication actor) {
		boolean isSuperAdmin = hasRole(actor, Role.SUPER_ADMIN);
		String targetTenant = resolveTargetTenantForLookup(id, tenantId, isSuperAdmin, "User not found: " + id);
		return tenantTx.write(targetTenant, () -> {
			UserAccount target = userAccountRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));

			validateMutableTarget(target, actor, request.enabled(), false);

			boolean enabled = request.enabled();
			if (keycloakProperties.enabled()) {
				keycloakIdentityService.updateUserEnabled(target.getKeycloakUserId(), enabled);
			}
			target.setEnabled(enabled);

			return userMapper.toResponse(userAccountRepository.save(target));
		});
	}

	@Override
	public void resetUserPassword(UUID id, ResetPasswordRequest request, String tenantId, Authentication actor) {
		applyPasswordReset(id, request, tenantId, actor, false);
	}

	@Override
	public InviteActionResponse resendUserInvite(UUID id, String tenantId, Authentication actor) {
		return applyResendInvite(id, tenantId, actor, false, false);
	}

	@Override
	public void deleteUser(UUID id, String tenantId, Authentication actor) {
		applyDelete(id, tenantId, actor, false);
	}

	// ---- Scoped patient provisioning (/api/v1/users/patients) ----

	@Override
	public UserResponse provisionPatientAccount(CreatePatientAccountRequest request, Authentication actor) {
		boolean isSuperAdmin = hasRole(actor, Role.SUPER_ADMIN);
		String targetTenant = resolveTargetTenant(request.tenantId(), isSuperAdmin);
		String email = request.email().trim().toLowerCase(Locale.ROOT);
		String resolvedUsername;
		if (request.username() != null && !request.username().isBlank()) {
			resolvedUsername = request.username().trim();
		} else {
			resolvedUsername = tenantTx.read(targetTenant, () -> deriveUsernameFromEmail(email));
		}

		boolean hasPassword = request.password() != null && !request.password().isBlank();
		Boolean sendInvite = request.sendInviteEmail() != null ? request.sendInviteEmail() : !hasPassword;

		CreateAdminRequest userRequest = new CreateAdminRequest(
			resolvedUsername,
			email,
			request.password(),
			request.fullName(),
			Role.PATIENT,
			targetTenant,
			sendInvite
		);
		return createUser(userRequest, actor);
	}

	@Override
	public InviteActionResponse resendPatientInvite(UUID id, String tenantId, Authentication actor) {
		return applyResendInvite(id, tenantId, actor, false, true);
	}

	// ---- Dedicated admin management (/api/v1/admin/admins) ----

	@Override
	public UserResponse createAdmin(CreateAdminAccountRequest request, Authentication actor) {
		CreateAdminRequest userRequest = new CreateAdminRequest(
			request.username(),
			request.email(),
			request.password(),
			request.fullName(),
			Role.ADMIN,
			request.tenantId(),
			request.sendInviteEmail()
		);
		return createUser(userRequest, actor);
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<UserResponse> listAdmins(
		String tenantId,
		Boolean enabled,
		String search,
		boolean includeSuperAdmin,
		Boolean allTenants,
		int page,
		int size,
		String sortBy,
		String sortDir,
		Authentication actor
	) {
		return listAdmins(
			tenantId,
			enabled,
			search,
			includeSuperAdmin,
			allTenants,
			false,
			page,
			size,
			sortBy,
			sortDir,
			actor
		);
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<UserResponse> listAdmins(
		String tenantId,
		Boolean enabled,
		String search,
		boolean includeSuperAdmin,
		Boolean allTenants,
		boolean includeDeleted,
		int page,
		int size,
		String sortBy,
		String sortDir,
		Authentication actor
	) {
		boolean isSuperAdmin = hasRole(actor, Role.SUPER_ADMIN);
		if (!isSuperAdmin && Boolean.TRUE.equals(allTenants)) {
			throw new ForbiddenOperationException("Organization admin cannot query admins across all tenants");
		}

		String effectiveTenantFilter;
		if (tenantId != null && !tenantId.isBlank()) {
			effectiveTenantFilter = resolveTargetTenant(tenantId, isSuperAdmin);
		} else if (isSuperAdmin && !Boolean.FALSE.equals(allTenants)) {
			effectiveTenantFilter = null; // SuperAdmin sees admins across all tenants by default
		} else {
			effectiveTenantFilter = TenantContext.getTenantId();
		}

		Set<Role> roles = includeSuperAdmin ? ADMIN_READ_ROLES : MANAGED_ADMIN_ROLES;
		PageResponse<UserAccount> result = adminQueryRepository.searchUsers(
			effectiveTenantFilter,
			roles,
			enabled,
			search,
			includeDeleted,
			page,
			size,
			sortBy,
			sortDir
		);

		List<UserResponse> content = result.content().stream()
			.map(userMapper::toResponse)
			.toList();
		return PageResponse.of(content, result.page(), result.size(), result.totalElements());
	}

	@Override
	public UserResponse getAdminById(UUID id, String tenantId, Authentication actor) {
		boolean isSuperAdmin = hasRole(actor, Role.SUPER_ADMIN);
		String targetTenant = resolveTargetTenantForLookup(id, tenantId, isSuperAdmin, "Admin not found: " + id);
		return tenantTx.read(targetTenant, () -> {
			UserAccount account = userAccountRepository.findByIdAndRoleInAndDeletedFalse(id, ADMIN_READ_ROLES)
				.orElseThrow(() -> new ResourceNotFoundException("Admin not found: " + id));
			return userMapper.toResponse(account);
		});
	}

	@Override
	public UserResponse updateAdmin(UUID id, UpdateAdminRequest request, String tenantId, Authentication actor) {
		PatchUserRequest patch = new PatchUserRequest(request.email(), request.fullName(), null, request.enabled());
		return applyUserUpdate(id, patch, tenantId, actor, true);
	}

	@Override
	public UserResponse patchAdmin(UUID id, PatchAdminRequest request, String tenantId, Authentication actor) {
		PatchUserRequest patch = new PatchUserRequest(request.email(), request.fullName(), null, request.enabled());
		return applyUserUpdate(id, patch, tenantId, actor, true);
	}

	@Override
	public UserResponse updateAdminStatus(UUID id, UpdateAdminStatusRequest request, String tenantId, Authentication actor) {
		boolean isSuperAdmin = hasRole(actor, Role.SUPER_ADMIN);
		String targetTenant = resolveTargetTenantForLookup(id, tenantId, isSuperAdmin, "Admin not found: " + id);
		return tenantTx.write(targetTenant, () -> {
			UserAccount target = userAccountRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException("Admin not found: " + id));

			validateAdminEndpointTarget(target, id);
			validateMutableTarget(target, actor, request.enabled(), false);

			boolean enabled = request.enabled();
			if (keycloakProperties.enabled()) {
				keycloakIdentityService.updateUserEnabled(target.getKeycloakUserId(), enabled);
			}
			target.setEnabled(enabled);

			return userMapper.toResponse(userAccountRepository.save(target));
		});
	}

	@Override
	public void resetAdminPassword(UUID id, ResetPasswordRequest request, String tenantId, Authentication actor) {
		applyPasswordReset(id, request, tenantId, actor, true);
	}

	@Override
	public InviteActionResponse resendAdminInvite(UUID id, String tenantId, Authentication actor) {
		return applyResendInvite(id, tenantId, actor, true, false);
	}

	@Override
	public void deleteAdmin(UUID id, String tenantId, Authentication actor) {
		applyDelete(id, tenantId, actor, true);
	}

	// ---- Shared mutation helpers ----

	private UserResponse applyUserUpdate(
		UUID id,
		PatchUserRequest request,
		String tenantId,
		Authentication actor,
		boolean adminOnly
	) {
		boolean isSuperAdmin = hasRole(actor, Role.SUPER_ADMIN);
		String notFoundMsg = (adminOnly ? "Admin not found: " : "User not found: ") + id;
		String targetTenant = resolveTargetTenantForLookup(id, tenantId, isSuperAdmin, notFoundMsg);

		return tenantTx.write(targetTenant, () -> {
			UserAccount target = userAccountRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException(notFoundMsg));

			if (adminOnly) {
				validateAdminEndpointTarget(target, id);
			}
			validateMutableTarget(target, actor, request.enabled(), false);

			if (request.role() != null && request.role().isPlatformScoped()) {
				throw new ForbiddenOperationException("Cannot promote a user to SUPER_ADMIN");
			}

			String newEmail = null;
			if (request.email() != null && !request.email().isBlank()) {
				String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
				if (!normalizedEmail.equalsIgnoreCase(target.getEmail())
					&& userAccountRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, target.getId())) {
					throw new DuplicateResourceException("Email already exists in tenant: " + normalizedEmail);
				}
				newEmail = normalizedEmail;
			}

			String newFullName = (request.fullName() != null && !request.fullName().isBlank())
				? request.fullName().trim()
				: null;

			Role previousRole = target.getRole();
			Role newRole = (!adminOnly && request.role() != null) ? request.role() : previousRole;
			Boolean newEnabled = request.enabled();

			if (keycloakProperties.enabled()) {
				if (newEmail != null || newFullName != null || newEnabled != null) {
					keycloakIdentityService.updateUserProfile(
						target.getKeycloakUserId(),
						newEmail,
						newFullName,
						newEnabled
					);
				}
				if (newRole != previousRole) {
					keycloakIdentityService.replaceRealmRole(target.getKeycloakUserId(), previousRole, newRole);
				}
			}

			if (newEmail != null) {
				target.setEmail(newEmail);
			}
			if (newFullName != null) {
				target.setFullName(newFullName);
			}
			if (newRole != previousRole) {
				target.setRole(newRole);
			}
			if (newEnabled != null) {
				target.setEnabled(newEnabled);
			}

			return userMapper.toResponse(userAccountRepository.save(target));
		});
	}

	private void applyPasswordReset(
		UUID id,
		ResetPasswordRequest request,
		String tenantId,
		Authentication actor,
		boolean adminOnly
	) {
		boolean isSuperAdmin = hasRole(actor, Role.SUPER_ADMIN);
		String notFoundMsg = (adminOnly ? "Admin not found: " : "User not found: ") + id;
		String targetTenant = resolveTargetTenantForLookup(id, tenantId, isSuperAdmin, notFoundMsg);

		tenantTx.writeVoid(targetTenant, () -> {
			UserAccount target = userAccountRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException(notFoundMsg));

			if (adminOnly) {
				validateAdminEndpointTarget(target, id);
			}
			if (target.getRole() == Role.SUPER_ADMIN) {
				throw new ForbiddenOperationException("The singleton SUPER_ADMIN account cannot be modified");
			}

			if (keycloakProperties.enabled()) {
				keycloakIdentityService.resetPassword(target.getKeycloakUserId(), request.newPassword());
				keycloakIdentityService.updateEmailVerified(target.getKeycloakUserId(), true);
			}
			Instant now = Instant.now();
			target.setPasswordHash(passwordEncoder.encode(request.newPassword()));
			target.setPasswordSet(true);
			target.setEmailVerified(true);
			target.setPasswordChangedAt(now);
			userAccountRepository.save(target);
			passwordActionTokenRepository.invalidateAllOpenTokensByUser(target.getId(), now);
		});
	}

	private InviteActionResponse applyResendInvite(
		UUID id,
		String tenantId,
		Authentication actor,
		boolean adminOnly,
		boolean patientOnly
	) {
		boolean isSuperAdmin = hasRole(actor, Role.SUPER_ADMIN);
		String notFoundMsg = (adminOnly ? "Admin not found: " : (patientOnly ? "Patient user not found: " : "User not found: ")) + id;
		String targetTenant = resolveTargetTenantForLookup(id, tenantId, isSuperAdmin, notFoundMsg);

		return tenantTx.write(targetTenant, () -> {
			UserAccount target = userAccountRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException(notFoundMsg));

			if (adminOnly) {
				validateAdminEndpointTarget(target, id);
			}
			if (patientOnly && target.getRole() != Role.PATIENT) {
				throw new ForbiddenOperationException("Clinical staff can only resend invitations for PATIENT accounts");
			}
			if (target.getRole() == Role.SUPER_ADMIN) {
				throw new ForbiddenOperationException("The singleton SUPER_ADMIN account cannot receive invite emails");
			}
			if (!target.isEnabled()) {
				throw new ForbiddenOperationException("Cannot send invitation email to a disabled user account");
			}

			boolean emailSent = passwordTokenService.sendSetPasswordInvite(target);
			Instant sentAt = emailSent ? Instant.now() : target.getInviteSentAt();
			if (emailSent) {
				target.setInviteSentAt(sentAt);
				userAccountRepository.save(target);
			}

			PortalType portalType = passwordTokenService.resolvePortalForRole(target.getRole());
			String message = emailSent
				? "Invitation email sent successfully"
				: "Invitation token generated, but email delivery is disabled or SMTP is unreachable";
			return new InviteActionResponse(
				target.getId(),
				target.getUsername(),
				target.getEmail(),
				portalType,
				emailSent,
				sentAt,
				message
			);
		});
	}

	private String deriveUsernameFromEmail(String email) {
		String localPart = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
		String cleaned = localPart.replaceAll("[^a-zA-Z0-9._-]", "").toLowerCase(Locale.ROOT);
		if (cleaned.length() < 3) {
			cleaned = cleaned + "_" + UUID.randomUUID().toString().substring(0, 6);
		}
		if (!userAccountRepository.existsByUsernameIgnoreCase(cleaned)) {
			return cleaned;
		}
		return cleaned + "_" + UUID.randomUUID().toString().substring(0, 4);
	}

	private void applyDelete(UUID id, String tenantId, Authentication actor, boolean adminOnly) {
		boolean isSuperAdmin = hasRole(actor, Role.SUPER_ADMIN);
		String notFoundMsg = (adminOnly ? "Admin not found: " : "User not found: ") + id;
		String targetTenant = resolveTargetTenantForLookup(id, tenantId, isSuperAdmin, notFoundMsg);

		tenantTx.writeVoid(targetTenant, () -> {
			UserAccount target = userAccountRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException(notFoundMsg));

			if (adminOnly) {
				validateAdminEndpointTarget(target, id);
			}
			validateMutableTarget(target, actor, null, true);

			if (keycloakProperties.enabled()) {
				keycloakIdentityService.updateUserEnabled(target.getKeycloakUserId(), false);
			}
			target.setDeleted(true);
			target.setEnabled(false);
			target.setDeletedAt(Instant.now());
			userAccountRepository.save(target);
		});
	}

	private void validateAdminEndpointTarget(UserAccount target, UUID id) {
		if (!ADMIN_READ_ROLES.contains(target.getRole())) {
			throw new ResourceNotFoundException("Admin not found: " + id);
		}
	}

	private void validateMutableTarget(UserAccount target, Authentication actor, Boolean newEnabled, boolean deleting) {
		if (target.getRole() == Role.SUPER_ADMIN) {
			String action = deleting ? "deleted" : "modified";
			throw new ForbiddenOperationException("The singleton SUPER_ADMIN account cannot be " + action);
		}
		if (deleting && target.getUsername().equalsIgnoreCase(actor.getName())) {
			throw new ForbiddenOperationException("You cannot delete your own account");
		}
		if (Boolean.FALSE.equals(newEnabled) && target.getUsername().equalsIgnoreCase(actor.getName())) {
			throw new ForbiddenOperationException("You cannot disable your own account");
		}
	}

	private String resolveTargetTenantForLookup(UUID id, String requestedTenant, boolean isSuperAdmin, String notFoundMessage) {
		if (requestedTenant != null && !requestedTenant.isBlank()) {
			return resolveTargetTenant(requestedTenant, isSuperAdmin);
		}
		if (isSuperAdmin) {
			return adminQueryRepository.findByIdCrossTenant(id)
				.map(UserAccount::getTenantId)
				.orElseThrow(() -> new ResourceNotFoundException(notFoundMessage));
		}
		return TenantContext.getTenantId();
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

	private boolean matchesSearch(UserAccount user, String searchLower) {
		return containsIgnoreCase(user.getUsername(), searchLower)
			|| containsIgnoreCase(user.getEmail(), searchLower)
			|| containsIgnoreCase(user.getFullName(), searchLower);
	}

	private boolean containsIgnoreCase(String value, String searchLower) {
		return value != null && value.toLowerCase(Locale.ROOT).contains(searchLower);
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
