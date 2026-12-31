package com.discovery.healthcare.auth.service;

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
import com.discovery.healthcare.auth.entity.Role;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

/**
 * Multi-tenant user and administrator management operations for SuperAdmin and Organization Admins.
 * Supports provisioning {@code ADMIN}, {@code PROVIDER}, {@code PATIENT}, and other tenant roles
 * while keeping {@code SUPER_ADMIN} strictly singular.
 */
public interface AdminManagementService {

	// ---- General user management (/api/v1/admin/users) ----

	UserResponse createUser(CreateAdminRequest request, Authentication actor);

	List<UserResponse> listUsers(String tenantId, Authentication actor);

	List<UserResponse> listUsers(String tenantId, Role role, Boolean enabled, String search, Authentication actor);

	List<UserResponse> listUsers(
		String tenantId,
		Role role,
		Boolean enabled,
		String search,
		boolean includeDeleted,
		Authentication actor
	);

	UserResponse getUserById(UUID id, String tenantId, Authentication actor);

	UserResponse updateUser(UUID id, UpdateUserRequest request, String tenantId, Authentication actor);

	UserResponse patchUser(UUID id, PatchUserRequest request, String tenantId, Authentication actor);

	UserResponse updateUserStatus(UUID id, UpdateAdminStatusRequest request, String tenantId, Authentication actor);

	void resetUserPassword(UUID id, ResetPasswordRequest request, String tenantId, Authentication actor);

	InviteActionResponse resendUserInvite(UUID id, String tenantId, Authentication actor);

	void deleteUser(UUID id, String tenantId, Authentication actor);

	// ---- Scoped patient provisioning (/api/v1/users/patients) ----

	UserResponse provisionPatientAccount(CreatePatientAccountRequest request, Authentication actor);

	InviteActionResponse resendPatientInvite(UUID id, String tenantId, Authentication actor);

	// ---- Dedicated admin management (/api/v1/admin/admins) ----

	UserResponse createAdmin(CreateAdminAccountRequest request, Authentication actor);

	PageResponse<UserResponse> listAdmins(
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
	);

	PageResponse<UserResponse> listAdmins(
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
	);

	UserResponse getAdminById(UUID id, String tenantId, Authentication actor);

	UserResponse updateAdmin(UUID id, UpdateAdminRequest request, String tenantId, Authentication actor);

	UserResponse patchAdmin(UUID id, PatchAdminRequest request, String tenantId, Authentication actor);

	UserResponse updateAdminStatus(UUID id, UpdateAdminStatusRequest request, String tenantId, Authentication actor);

	void resetAdminPassword(UUID id, ResetPasswordRequest request, String tenantId, Authentication actor);

	InviteActionResponse resendAdminInvite(UUID id, String tenantId, Authentication actor);

	void deleteAdmin(UUID id, String tenantId, Authentication actor);
}
