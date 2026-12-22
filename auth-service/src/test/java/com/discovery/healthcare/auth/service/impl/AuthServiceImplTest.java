package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.dto.request.LoginRequest;
import com.discovery.healthcare.auth.dto.response.AuthTokenResponse;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.entity.UserAccount;
import com.discovery.healthcare.auth.exception.ForbiddenOperationException;
import com.discovery.healthcare.auth.exception.UnauthorizedException;
import com.discovery.healthcare.auth.mapper.UserMapper;
import com.discovery.healthcare.auth.repository.TenantRepository;
import com.discovery.healthcare.auth.repository.UserAccountRepository;
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import com.discovery.healthcare.auth.tenant.TenantContext;
import com.discovery.healthcare.auth.tenant.TenantTransactionExecutor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

	@Mock
	private UserAccountRepository userAccountRepository;

	@Mock
	private TenantRepository tenantRepository;

	@Mock
	private KeycloakIdentityService keycloakIdentityService;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtDecoder jwtDecoder;

	private AuthServiceImpl authService;

	@BeforeEach
	void setUp() {
		TenantContext.clear();
		PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
		lenient().when(txManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
		TenantTransactionExecutor tenantTx = new TenantTransactionExecutor(txManager);
		authService = new AuthServiceImpl(
			userAccountRepository,
			tenantRepository,
			tenantTx,
			keycloakIdentityService,
			passwordEncoder,
			jwtDecoder,
			new UserMapper()
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void login_returnsTokensAndUserForValidCredentials() {
		UserAccount account = UserAccount.builder()
			.id(UUID.randomUUID())
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.username("superadmin")
			.email("superadmin@deltacare.com")
			.passwordHash("hashed")
			.fullName("System Super Admin")
			.role(Role.SUPER_ADMIN)
			.enabled(true)
			.build();

		when(userAccountRepository.findActiveByUsernameOrEmail("superadmin", "superadmin"))
			.thenReturn(Optional.of(account));
		when(passwordEncoder.matches("SuperAdmin@123", "hashed")).thenReturn(true);
		when(keycloakIdentityService.login("superadmin", "SuperAdmin@123"))
			.thenReturn(new KeycloakIdentityService.KeycloakTokenPayload("access-jwt", "refresh-jwt", "Bearer", 3600, 1800));

		AuthTokenResponse response = authService.login(new LoginRequest("superadmin", "SuperAdmin@123"));

		assertEquals("access-jwt", response.accessToken());
		assertEquals("refresh-jwt", response.refreshToken());
		assertEquals(Role.SUPER_ADMIN, response.user().role());
		assertEquals(TenantContext.PLATFORM_TENANT_ID, response.user().tenantId());
	}

	@Test
	void login_rejectsInactiveTenant() {
		Tenant inactive = Tenant.builder()
			.id(UUID.randomUUID())
			.tenantCode("inactive-clinic")
			.active(false)
			.build();
		when(tenantRepository.findByTenantCodeIgnoreCase("inactive-clinic")).thenReturn(Optional.of(inactive));

		assertThrows(
			ForbiddenOperationException.class,
			() -> authService.login(new LoginRequest("dr_smith", "Pass@123", "inactive-clinic"))
		);
	}

	@Test
	void login_rejectsDisabledUser() {
		UserAccount disabled = UserAccount.builder()
			.id(UUID.randomUUID())
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.username("admin_disabled")
			.enabled(false)
			.build();
		when(userAccountRepository.findActiveByUsernameOrEmail("admin_disabled", "admin_disabled"))
			.thenReturn(Optional.of(disabled));

		assertThrows(
			ForbiddenOperationException.class,
			() -> authService.login(new LoginRequest("admin_disabled", "anything"))
		);
	}

	@Test
	void login_rejectsInvalidPassword() {
		UserAccount account = UserAccount.builder()
			.id(UUID.randomUUID())
			.tenantId(TenantContext.PLATFORM_TENANT_ID)
			.username("superadmin")
			.passwordHash("hashed")
			.enabled(true)
			.build();
		when(userAccountRepository.findActiveByUsernameOrEmail("superadmin", "superadmin"))
			.thenReturn(Optional.of(account));
		when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

		assertThrows(
			UnauthorizedException.class,
			() -> authService.login(new LoginRequest("superadmin", "wrong"))
		);
	}

	@Test
	void login_rejectsSoftDeletedUser() {
		when(userAccountRepository.findActiveByUsernameOrEmail("deleted_user", "deleted_user"))
			.thenReturn(Optional.empty());

		assertThrows(
			UnauthorizedException.class,
			() -> authService.login(new LoginRequest("deleted_user", "anything"))
		);
	}
}
