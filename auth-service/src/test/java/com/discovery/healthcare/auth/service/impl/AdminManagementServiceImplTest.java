package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.config.KeycloakProperties;
import com.discovery.healthcare.auth.dto.request.CreateAdminAccountRequest;
import com.discovery.healthcare.auth.dto.request.CreateAdminRequest;
import com.discovery.healthcare.auth.dto.request.PatchAdminRequest;
import com.discovery.healthcare.auth.dto.request.ResetPasswordRequest;
import com.discovery.healthcare.auth.dto.request.UpdateAdminRequest;
import com.discovery.healthcare.auth.dto.request.UpdateAdminStatusRequest;
import com.discovery.healthcare.auth.dto.request.UpdateUserRequest;
import com.discovery.healthcare.auth.dto.response.PageResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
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
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import com.discovery.healthcare.auth.service.PasswordTokenService;
import com.discovery.healthcare.auth.tenant.TenantContext;
import com.discovery.healthcare.auth.tenant.TenantTransactionExecutor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminManagementServiceImplTest {

	@Mock
	private UserAccountRepository userAccountRepository;

	@Mock
	private TenantRepository tenantRepository;

	@Mock
	private AdminQueryRepository adminQueryRepository;

	@Mock
	private PasswordActionTokenRepository passwordActionTokenRepository;

	@Mock
	private KeycloakIdentityService keycloakIdentityService;

	@Mock
	private PasswordTokenService passwordTokenService;

	@Mock
	private PasswordEncoder passwordEncoder;

	private KeycloakProperties keycloakEnabledProps;
	private TenantTransactionExecutor tenantTx;
	private AdminManagementServiceImpl service;
	private Authentication superAdminAuth;

	@BeforeEach
	void setUp() {
		TenantContext.clear();
		PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
		lenient().when(txManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
		tenantTx = new TenantTransactionExecutor(txManager);
		keycloakEnabledProps = new KeycloakProperties(
			true, "http://localhost:8090", "deltacare", "client", "secret",
			"master", "admin-cli", "admin", "admin"
		);
		service = new AdminManagementServiceImpl(
			userAccountRepository,
			tenantRepository,
			adminQueryRepository,
			passwordActionTokenRepository,
			tenantTx,
			keycloakIdentityService,
			keycloakEnabledProps,
			passwordTokenService,
			passwordEncoder,
			new UserMapper()
		);
		superAdminAuth = new UsernamePasswordAuthenticationToken(
			"superadmin",
			"N/A",
			List.of(new SimpleGrantedAuthority(Role.SUPER_ADMIN.authority()))
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void createUser_provisionsTenantAdminLinkedToKeycloakOrg() {
		UUID actorId = UUID.randomUUID();
		UserAccount actor = UserAccount.builder()
			.id(actorId)
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.username("superadmin")
			.role(Role.SUPER_ADMIN)
			.build();
		Tenant tenant = Tenant.builder()
			.id(UUID.randomUUID())
			.tenantCode("mayo-clinic")
			.keycloakOrgId("kc-org-1")
			.active(true)
			.build();

		CreateAdminRequest request = new CreateAdminRequest(
			"dr_smith",
			"Dr.Smith@mayo.org",
			"StrongPass@123",
			"Dr. John Smith",
			Role.PROVIDER,
			"mayo-clinic"
		);

		when(tenantRepository.findByTenantCodeIgnoreCase("mayo-clinic")).thenReturn(Optional.of(tenant));
		when(userAccountRepository.findByUsernameIgnoreCaseAndDeletedFalse("superadmin")).thenReturn(Optional.of(actor));
		when(userAccountRepository.existsByUsernameIgnoreCase("dr_smith")).thenReturn(false);
		when(userAccountRepository.existsByEmailIgnoreCase("dr.smith@mayo.org")).thenReturn(false);
		when(keycloakIdentityService.createUser(
			"mayo-clinic", "kc-org-1", "dr_smith", "dr.smith@mayo.org", "Dr. John Smith", "StrongPass@123", Role.PROVIDER
		)).thenReturn("kc-uuid-123");
		when(passwordEncoder.encode("StrongPass@123")).thenReturn("hashed-pw");
		when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(inv -> {
			UserAccount saved = inv.getArgument(0);
			saved.setId(UUID.randomUUID());
			return saved;
		});

		UserResponse response = service.createUser(request, superAdminAuth);

		assertEquals(Role.PROVIDER, response.role());
		assertEquals("mayo-clinic", response.tenantId());
		assertEquals("kc-uuid-123", response.keycloakUserId());
		assertEquals(actorId, response.createdBy());

		ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
		verify(userAccountRepository).save(captor.capture());
		assertEquals(Role.PROVIDER, captor.getValue().getRole());
		assertEquals("mayo-clinic", captor.getValue().getTenantId());
	}

	@Test
	void createAdmin_skipsKeycloakWhenDisabled() {
		KeycloakProperties disabledProps = new KeycloakProperties(
			false, "http://localhost:8090", "deltacare", "client", "secret",
			"master", "admin-cli", "admin", "admin"
		);
		AdminManagementServiceImpl localService = new AdminManagementServiceImpl(
			userAccountRepository,
			tenantRepository,
			adminQueryRepository,
			passwordActionTokenRepository,
			tenantTx,
			keycloakIdentityService,
			disabledProps,
			passwordTokenService,
			passwordEncoder,
			new UserMapper()
		);

		UserAccount actor = UserAccount.builder()
			.id(UUID.randomUUID())
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.username("superadmin")
			.role(Role.SUPER_ADMIN)
			.build();
		when(userAccountRepository.findByUsernameIgnoreCaseAndDeletedFalse("superadmin")).thenReturn(Optional.of(actor));
		when(userAccountRepository.existsByUsernameIgnoreCase("ops_admin")).thenReturn(false);
		when(userAccountRepository.existsByEmailIgnoreCase("ops@deltacare.com")).thenReturn(false);
		when(passwordEncoder.encode("StrongPass@123")).thenReturn("hashed");
		when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(inv -> {
			UserAccount saved = inv.getArgument(0);
			saved.setId(UUID.randomUUID());
			return saved;
		});

		UserResponse created = localService.createAdmin(
			new CreateAdminAccountRequest("ops_admin", "ops@deltacare.com", "StrongPass@123", "Ops Admin"),
			superAdminAuth
		);

		assertEquals(Role.ADMIN, created.role());
		assertNull(created.keycloakUserId());
		verify(keycloakIdentityService, never()).createUser(any(), any(), any(), any(), any(), any(), any());
	}

	@Test
	void createUser_blocksCreatingSecondSuperAdmin() {
		CreateAdminRequest request = new CreateAdminRequest(
			"super2",
			"super2@deltacare.com",
			"StrongPass@123",
			"Second Super",
			Role.SUPER_ADMIN,
			null
		);

		assertThrows(ForbiddenOperationException.class, () -> service.createUser(request, superAdminAuth));
	}

	@Test
	void createUser_blocksOrgAdminFromAccessingAnotherTenant() {
		TenantContext.setTenantId("mayo-clinic");
		Authentication orgAdmin = new UsernamePasswordAuthenticationToken(
			"mayo_admin",
			"N/A",
			List.of(new SimpleGrantedAuthority(Role.ADMIN.authority()))
		);
		CreateAdminRequest request = new CreateAdminRequest(
			"user1",
			"user1@cleveland.org",
			"StrongPass@123",
			"User One",
			Role.PATIENT,
			"cleveland-clinic"
		);

		assertThrows(ForbiddenOperationException.class, () -> service.createUser(request, orgAdmin));
	}

	@Test
	void createUser_rollsBackKeycloakUserWhenDatabaseSaveFails() {
		UserAccount actor = UserAccount.builder()
			.id(UUID.randomUUID())
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.username("superadmin")
			.role(Role.SUPER_ADMIN)
			.build();
		CreateAdminRequest request = new CreateAdminRequest(
			"admin_two",
			"admin.two@deltacare.com",
			"StrongPass@123",
			"Admin Two"
		);

		when(userAccountRepository.findByUsernameIgnoreCaseAndDeletedFalse("superadmin")).thenReturn(Optional.of(actor));
		when(userAccountRepository.existsByUsernameIgnoreCase("admin_two")).thenReturn(false);
		when(userAccountRepository.existsByEmailIgnoreCase("admin.two@deltacare.com")).thenReturn(false);
		when(keycloakIdentityService.createUser(
			TenantContext.PLATFORM_TENANT_ID, null, "admin_two", "admin.two@deltacare.com", "Admin Two", "StrongPass@123", Role.ADMIN
		)).thenReturn("kc-rollback-1");
		when(passwordEncoder.encode("StrongPass@123")).thenReturn("hashed");
		when(userAccountRepository.save(any(UserAccount.class))).thenThrow(new RuntimeException("DB write failed"));

		assertThrows(RuntimeException.class, () -> service.createUser(request, superAdminAuth));
		verify(keycloakIdentityService).deleteUser("kc-rollback-1");
	}

	@Test
	void createUser_rejectsDuplicateUsername() {
		UserAccount actor = UserAccount.builder()
			.id(UUID.randomUUID())
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.username("superadmin")
			.role(Role.SUPER_ADMIN)
			.build();
		CreateAdminRequest request = new CreateAdminRequest(
			"superadmin",
			"other@deltacare.com",
			"StrongPass@123",
			"Other"
		);
		when(userAccountRepository.findByUsernameIgnoreCaseAndDeletedFalse("superadmin")).thenReturn(Optional.of(actor));
		when(userAccountRepository.existsByUsernameIgnoreCase("superadmin")).thenReturn(true);

		assertThrows(DuplicateResourceException.class, () -> service.createUser(request, superAdminAuth));
	}

	@Test
	void listAdmins_allowsAdminToSeeOtherAdminsInOwnTenantOnly() {
		TenantContext.setTenantId("mayo-clinic");
		Authentication orgAdmin = new UsernamePasswordAuthenticationToken(
			"mayo_admin1",
			"N/A",
			List.of(new SimpleGrantedAuthority(Role.ADMIN.authority()))
		);
		UserAccount otherAdmin = UserAccount.builder()
			.id(UUID.randomUUID())
			.tenantId("mayo-clinic")
			.username("mayo_admin2")
			.email("admin2@mayo.org")
			.fullName("Mayo Admin Two")
			.role(Role.ADMIN)
			.enabled(true)
			.build();

		when(adminQueryRepository.searchUsers(
			eq("mayo-clinic"), eq(Set.of(Role.ADMIN)), eq(null), eq(null), eq(false), eq(0), eq(20), eq("createdAt"), eq("desc")
		)).thenReturn(PageResponse.of(List.of(otherAdmin), 0, 20, 1));

		PageResponse<UserResponse> page = service.listAdmins(
			null, null, null, false, null, 0, 20, "createdAt", "desc", orgAdmin
		);

		assertEquals(1, page.totalElements());
		assertEquals("mayo_admin2", page.content().getFirst().username());
		assertThrows(
			ForbiddenOperationException.class,
			() -> service.listAdmins(null, null, null, false, true, 0, 20, "createdAt", "desc", orgAdmin)
		);
	}

	@Test
	void updateAdmin_andPatchAdmin_syncWithKeycloakAndRejectNonAdminTarget() {
		UUID adminId = UUID.randomUUID();
		UserAccount target = UserAccount.builder()
			.id(adminId)
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.keycloakUserId("kc-admin-1")
			.username("admin_one")
			.email("old@deltacare.com")
			.fullName("Old Name")
			.role(Role.ADMIN)
			.enabled(true)
			.build();

		when(adminQueryRepository.findByIdCrossTenant(adminId)).thenReturn(Optional.of(target));
		when(userAccountRepository.findByIdAndDeletedFalse(adminId)).thenReturn(Optional.of(target));
		when(userAccountRepository.existsByEmailIgnoreCaseAndIdNot("new@deltacare.com", adminId)).thenReturn(false);
		when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

		UserResponse updated = service.updateAdmin(
			adminId,
			new UpdateAdminRequest("New@DeltaCare.com", "New Name", false),
			null,
			superAdminAuth
		);

		assertEquals("new@deltacare.com", updated.email());
		assertEquals("New Name", updated.fullName());
		assertFalse(updated.enabled());
		verify(keycloakIdentityService).updateUserProfile("kc-admin-1", "new@deltacare.com", "New Name", false);

		UserResponse patched = service.patchAdmin(adminId, new PatchAdminRequest(null, "Patched Name", null), null, superAdminAuth);
		assertEquals("Patched Name", patched.fullName());

		UUID patientId = UUID.randomUUID();
		UserAccount patient = UserAccount.builder()
			.id(patientId)
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.username("patient1")
			.role(Role.PATIENT)
			.build();
		when(adminQueryRepository.findByIdCrossTenant(patientId)).thenReturn(Optional.of(patient));
		when(userAccountRepository.findByIdAndDeletedFalse(patientId)).thenReturn(Optional.of(patient));

		assertThrows(
			ResourceNotFoundException.class,
			() -> service.patchAdmin(patientId, new PatchAdminRequest(null, "Nope", null), null, superAdminAuth)
		);
	}

	@Test
	void updateUser_blocksPromotingToSuperAdmin_andReplacesKeycloakRole() {
		UUID userId = UUID.randomUUID();
		UserAccount user = UserAccount.builder()
			.id(userId)
			.tenantId("mayo-clinic")
			.keycloakUserId("kc-user-1")
			.username("staff_one")
			.email("staff@mayo.org")
			.fullName("Staff One")
			.role(Role.STAFF)
			.enabled(true)
			.build();

		when(adminQueryRepository.findByIdCrossTenant(userId)).thenReturn(Optional.of(user));
		when(userAccountRepository.findByIdAndDeletedFalse(userId)).thenReturn(Optional.of(user));
		when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

		assertThrows(
			ForbiddenOperationException.class,
			() -> service.updateUser(
				userId,
				new UpdateUserRequest("staff@mayo.org", "Staff One", Role.SUPER_ADMIN, true),
				null,
				superAdminAuth
			)
		);

		UserResponse promoted = service.updateUser(
			userId,
			new UpdateUserRequest("staff@mayo.org", "Staff One", Role.ADMIN, true),
			null,
			superAdminAuth
		);
		assertEquals(Role.ADMIN, promoted.role());
		verify(keycloakIdentityService).replaceRealmRole("kc-user-1", Role.STAFF, Role.ADMIN);
	}

	@Test
	void resetAdminPassword_syncsKeycloakAndBlocksSuperAdmin() {
		UUID adminId = UUID.randomUUID();
		UserAccount admin = UserAccount.builder()
			.id(adminId)
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.keycloakUserId("kc-admin-9")
			.username("admin_nine")
			.role(Role.ADMIN)
			.enabled(true)
			.build();
		when(adminQueryRepository.findByIdCrossTenant(adminId)).thenReturn(Optional.of(admin));
		when(userAccountRepository.findByIdAndDeletedFalse(adminId)).thenReturn(Optional.of(admin));
		when(passwordEncoder.encode("NewStrong@999")).thenReturn("new-hash");

		service.resetAdminPassword(adminId, new ResetPasswordRequest("NewStrong@999"), null, superAdminAuth);
		verify(keycloakIdentityService).resetPassword("kc-admin-9", "NewStrong@999");
		assertEquals("new-hash", admin.getPasswordHash());

		UUID superId = UUID.randomUUID();
		UserAccount superAdmin = UserAccount.builder()
			.id(superId)
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.username("superadmin")
			.role(Role.SUPER_ADMIN)
			.build();
		when(adminQueryRepository.findByIdCrossTenant(superId)).thenReturn(Optional.of(superAdmin));
		when(userAccountRepository.findByIdAndDeletedFalse(superId)).thenReturn(Optional.of(superAdmin));

		assertThrows(
			ForbiddenOperationException.class,
			() -> service.resetAdminPassword(superId, new ResetPasswordRequest("Hacked@123"), null, superAdminAuth)
		);
	}

	@Test
	void updateUserStatus_blocksModifyingSuperAdmin() {
		UUID superAdminId = UUID.randomUUID();
		UserAccount superAdmin = UserAccount.builder()
			.id(superAdminId)
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.username("superadmin")
			.role(Role.SUPER_ADMIN)
			.enabled(true)
			.build();
		when(adminQueryRepository.findByIdCrossTenant(superAdminId)).thenReturn(Optional.of(superAdmin));
		when(userAccountRepository.findByIdAndDeletedFalse(superAdminId)).thenReturn(Optional.of(superAdmin));

		assertThrows(
			ForbiddenOperationException.class,
			() -> service.updateUserStatus(superAdminId, new UpdateAdminStatusRequest(false), null, superAdminAuth)
		);
	}

	@Test
	void deleteUser_blocksDeletingSuperAdmin() {
		UUID superAdminId = UUID.randomUUID();
		UserAccount superAdmin = UserAccount.builder()
			.id(superAdminId)
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.username("superadmin")
			.role(Role.SUPER_ADMIN)
			.build();
		when(adminQueryRepository.findByIdCrossTenant(superAdminId)).thenReturn(Optional.of(superAdmin));
		when(userAccountRepository.findByIdAndDeletedFalse(superAdminId)).thenReturn(Optional.of(superAdmin));

		assertThrows(
			ForbiddenOperationException.class,
			() -> service.deleteUser(superAdminId, null, superAdminAuth)
		);
	}

	@Test
	void deleteUser_softDeletesRecordAndDisablesKeycloakUser() {
		UUID userId = UUID.randomUUID();
		UserAccount user = UserAccount.builder()
			.id(userId)
			.tenantId("mayo-clinic")
			.keycloakUserId("kc-user-del")
			.username("temp_user")
			.email("temp@mayo.org")
			.role(Role.STAFF)
			.enabled(true)
			.deleted(false)
			.build();
		when(adminQueryRepository.findByIdCrossTenant(userId)).thenReturn(Optional.of(user));
		when(userAccountRepository.findByIdAndDeletedFalse(userId)).thenReturn(Optional.of(user));
		when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

		service.deleteUser(userId, null, superAdminAuth);

		assertTrue(user.isDeleted());
		assertFalse(user.isEnabled());
		assertNotNull(user.getDeletedAt());
		verify(userAccountRepository).save(user);
		verify(userAccountRepository, never()).delete(any());
		verify(keycloakIdentityService).updateUserEnabled("kc-user-del", false);
		verify(keycloakIdentityService, never()).deleteUser(any());
	}
}
