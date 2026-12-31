package com.discovery.healthcare.auth.controller;

import com.discovery.healthcare.auth.dto.request.CreateAdminAccountRequest;
import com.discovery.healthcare.auth.dto.request.PatchAdminRequest;
import com.discovery.healthcare.auth.dto.request.ResetPasswordRequest;
import com.discovery.healthcare.auth.dto.request.UpdateAdminRequest;
import com.discovery.healthcare.auth.dto.request.UpdateAdminStatusRequest;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.dto.response.InviteActionResponse;
import com.discovery.healthcare.auth.dto.response.PageResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.service.AdminManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

/**
 * Standard REST endpoints for managing platform and organization {@code ADMIN} accounts.
 * <ul>
 *   <li>{@code SUPER_ADMIN} can manage admins across all tenants or filter by {@code tenantId}.</li>
 *   <li>{@code ADMIN} can view and manage fellow admins within their own tenant scope.</li>
 *   <li>The singleton {@code SUPER_ADMIN} account is read-only and cannot be created, modified, or deleted here.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/admin/admins")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
@RequiredArgsConstructor
public class AdminController {

	private final AdminManagementService adminManagementService;

	@PostMapping
	public ResponseEntity<ApiResponse<UserResponse>> createAdmin(
		@Valid @RequestBody CreateAdminAccountRequest request,
		Authentication authentication
	) {
		UserResponse created = adminManagementService.createAdmin(request, authentication);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
			.path("/{id}")
			.buildAndExpand(created.id())
			.toUri();
		return ResponseEntity.created(location)
			.body(ApiResponse.ok("Admin account created successfully", created));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> listAdmins(
		@RequestParam(required = false) String tenantId,
		@RequestParam(required = false) Boolean enabled,
		@RequestParam(required = false) String search,
		@RequestParam(defaultValue = "false") boolean includeSuperAdmin,
		@RequestParam(required = false) Boolean allTenants,
		@RequestParam(defaultValue = "false") boolean includeDeleted,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size,
		@RequestParam(defaultValue = "createdAt") String sortBy,
		@RequestParam(defaultValue = "desc") String sortDir,
		Authentication authentication
	) {
		PageResponse<UserResponse> admins = adminManagementService.listAdmins(
			tenantId,
			enabled,
			search,
			includeSuperAdmin,
			allTenants,
			includeDeleted,
			page,
			size,
			sortBy,
			sortDir,
			authentication
		);
		return ResponseEntity.ok(ApiResponse.ok("Admins fetched", admins));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<UserResponse>> getAdminById(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		UserResponse admin = adminManagementService.getAdminById(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Admin fetched", admin));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<UserResponse>> updateAdmin(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody UpdateAdminRequest request,
		Authentication authentication
	) {
		UserResponse updated = adminManagementService.updateAdmin(id, request, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Admin updated successfully", updated));
	}

	@PatchMapping("/{id}")
	public ResponseEntity<ApiResponse<UserResponse>> patchAdmin(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody PatchAdminRequest request,
		Authentication authentication
	) {
		UserResponse updated = adminManagementService.patchAdmin(id, request, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Admin updated successfully", updated));
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<ApiResponse<UserResponse>> updateAdminStatus(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody UpdateAdminStatusRequest request,
		Authentication authentication
	) {
		UserResponse updated = adminManagementService.updateAdminStatus(id, request, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Admin status updated", updated));
	}

	@PatchMapping("/{id}/password")
	public ResponseEntity<ApiResponse<Void>> resetAdminPassword(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		@Valid @RequestBody ResetPasswordRequest request,
		Authentication authentication
	) {
		adminManagementService.resetAdminPassword(id, request, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Admin password reset successfully", null));
	}

	@PostMapping("/{id}/resend-invite")
	public ResponseEntity<ApiResponse<InviteActionResponse>> resendAdminInvite(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		InviteActionResponse response = adminManagementService.resendAdminInvite(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok(response.message(), response));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<Void>> deleteAdmin(
		@PathVariable UUID id,
		@RequestParam(required = false) String tenantId,
		Authentication authentication
	) {
		adminManagementService.deleteAdmin(id, tenantId, authentication);
		return ResponseEntity.ok(ApiResponse.ok("Admin deleted", null));
	}
}
