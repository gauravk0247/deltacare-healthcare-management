package com.discovery.healthcare.auth.controller;

import com.discovery.healthcare.auth.dto.request.CreateAdminRequest;
import com.discovery.healthcare.auth.dto.request.UpdateAdminStatusRequest;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.service.AdminManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Multi-tenant user management endpoints for SuperAdmin and Organization Admins.
 */
@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

	private final AdminManagementService adminManagementService;

	@PostMapping
	public ResponseEntity<ApiResponse<UserResponse>> createUser(
		@Valid @RequestBody CreateAdminRequest request,
		Authentication authentication
	) {
		UserResponse created = adminManagementService.createUser(request, authentication);
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.ok("User account created successfully", created));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<UserResponse>>> listUsers(
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		List<UserResponse> users = adminManagementService.listUsers(tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Users fetched", users));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<UserResponse>> getUserById(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		UserResponse user = adminManagementService.getUserById(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("User fetched", user));
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody UpdateAdminStatusRequest request,
		Authentication authentication
	) {
		UserResponse updated = adminManagementService.updateUserStatus(id, request, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("User status updated", updated));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<Void>> deleteUser(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		adminManagementService.deleteUser(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("User deleted", null));
	}
}
