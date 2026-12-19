package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.dto.request.CreateAdminRequest;
import com.discovery.healthcare.auth.dto.request.UpdateAdminStatusRequest;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.entity.UserAccount;
import com.discovery.healthcare.auth.exception.DuplicateResourceException;
import com.discovery.healthcare.auth.exception.ForbiddenOperationException;
import com.discovery.healthcare.auth.mapper.UserMapper;
import com.discovery.healthcare.auth.repository.TenantRepository;
import com.discovery.healthcare.auth.repository.UserAccountRepository;
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import com.discovery.healthcare.auth.tenant.TenantContext;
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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminManagementServiceImplTest {

	@Mock
	private UserAccountRepository userAccountRepository;

	@Mock
	private TenantRepository tenantRepository;

	@Mock
	private KeycloakIdentityService keycloakIdentityService;

	@Mock
	private PasswordEncoder passwordEncoder;

	private AdminManagementServiceImpl service;
	private Authentication superAdminAuth;

	@BeforeEach
	void setUp() {
		TenantContext.clear();
		service = new AdminManagementServiceImpl(
			userAccountRepository,
			tenantRepository,
			keycloakIdentityService,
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
		when(userAccountRepository.findByUsernameIgnoreCase("superadmin")).thenReturn(Optional.of(actor));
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

		when(userAccountRepository.findByUsernameIgnoreCase("superadmin")).thenReturn(Optional.of(actor));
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
		when(userAccountRepository.findByUsernameIgnoreCase("superadmin")).thenReturn(Optional.of(actor));
		when(userAccountRepository.existsByUsernameIgnoreCase("superadmin")).thenReturn(true);

		assertThrows(DuplicateResourceException.class, () -> service.createUser(request, superAdminAuth));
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
		when(userAccountRepository.findById(superAdminId)).thenReturn(Optional.of(superAdmin));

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
		when(userAccountRepository.findById(superAdminId)).thenReturn(Optional.of(superAdmin));

		assertThrows(
			ForbiddenOperationException.class,
			() -> service.deleteUser(superAdminId, null, superAdminAuth)
		);
	}
}
