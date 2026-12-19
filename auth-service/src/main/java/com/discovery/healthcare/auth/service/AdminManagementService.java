package com.discovery.healthcare.auth.service;

import com.discovery.healthcare.auth.dto.request.CreateAdminRequest;
import com.discovery.healthcare.auth.dto.request.UpdateAdminStatusRequest;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

/**
 * Multi-tenant user management operations for SuperAdmin and Organization Admins.
 * Supports provisioning {@code ADMIN}, {@code PROVIDER}, {@code PATIENT}, and other tenant roles
 * while keeping {@code SUPER_ADMIN} strictly singular.
 */
public interface AdminManagementService {

	UserResponse createUser(CreateAdminRequest request, Authentication actor);

	List<UserResponse> listUsers(String tenantId, Authentication actor);

	UserResponse getUserById(UUID id, String tenantId, Authentication actor);

	UserResponse updateUserStatus(UUID id, UpdateAdminStatusRequest request, String tenantId, Authentication actor);

	void deleteUser(UUID id, String tenantId, Authentication actor);
}
