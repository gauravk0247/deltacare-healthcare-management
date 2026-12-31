package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.client.AdminBootstrapClient;
import com.discovery.healthcare.auth.client.TenantBootstrapResult;
import com.discovery.healthcare.auth.client.feign.AdminPublicBrandingFeignClient;
import com.discovery.healthcare.auth.config.KeycloakProperties;
import com.discovery.healthcare.auth.dto.request.LoginRequest;
import com.discovery.healthcare.auth.dto.request.PatientRegistrationRequest;
import com.discovery.healthcare.auth.dto.response.AuthTokenResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.entity.PortalType;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.entity.UserAccount;
import com.discovery.healthcare.auth.exception.ForbiddenOperationException;
import com.discovery.healthcare.auth.exception.UnauthorizedException;
import com.discovery.healthcare.auth.mapper.UserMapper;
import com.discovery.healthcare.auth.repository.PasswordActionTokenQueryRepository;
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
	private PasswordActionTokenRepository passwordActionTokenRepository;

	@Mock
	private PasswordActionTokenQueryRepository passwordActionTokenQueryRepository;

	@Mock
	private KeycloakIdentityService keycloakIdentityService;

	@Mock
	private AdminBootstrapClient adminBootstrapClient;

	@Mock
	private PasswordTokenService passwordTokenService;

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
		KeycloakProperties keycloakProperties = new KeycloakProperties(
			false, "http://localhost:8090", "deltacare", "client", "secret",
			"master", "admin-cli", "admin", "admin"
		);
		authService = new AuthServiceImpl(
			userAccountRepository,
			tenantRepository,
			passwordActionTokenRepository,
			passwordActionTokenQueryRepository,
			tenantTx,
			keycloakIdentityService,
			keycloakProperties,
			adminBootstrapClient,
			passwordTokenService,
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

	@Test
	void login_resolvesTenantByWhiteLabelDomainAndEnforcesPortalRole() {
		Tenant mayo = Tenant.builder()
			.id(UUID.randomUUID())
			.tenantCode("mayo-clinic")
			.domain("mayo.org")
			.active(true)
			.build();
		UserAccount patient = UserAccount.builder()
			.id(UUID.randomUUID())
			.tenantId("mayo-clinic")
			.username("jane.patient")
			.email("jane@example.com")
			.passwordHash("hashed")
			.fullName("Jane Patient")
			.role(Role.PATIENT)
			.enabled(true)
			.build();

		when(tenantRepository.findByDomainIgnoreCase("mayo.org")).thenReturn(Optional.of(mayo));
		when(tenantRepository.findByTenantCodeIgnoreCase("mayo-clinic")).thenReturn(Optional.of(mayo));
		when(adminBootstrapClient.resolvePortal(PortalType.PATIENT, "mayo-clinic")).thenReturn(Optional.empty());
		when(adminBootstrapClient.resolvePortal(PortalType.ADMIN, "mayo-clinic")).thenReturn(Optional.empty());
		when(userAccountRepository.findActiveByUsernameOrEmail("jane.patient", "jane.patient"))
			.thenReturn(Optional.of(patient));
		when(passwordEncoder.matches("Pass@1234", "hashed")).thenReturn(true);
		when(keycloakIdentityService.login("jane.patient", "Pass@1234"))
			.thenReturn(new KeycloakIdentityService.KeycloakTokenPayload("pat-jwt", "pat-ref", "Bearer", 3600, 1800));

		AuthTokenResponse ok = authService.login(new LoginRequest(
			"jane.patient", "Pass@1234", null, "mayo.org", PortalType.PATIENT
		));
		assertEquals(Role.PATIENT, ok.user().role());
		assertEquals("mayo-clinic", ok.user().tenantId());

		assertThrows(
			ForbiddenOperationException.class,
			() -> authService.login(new LoginRequest(
				"jane.patient", "Pass@1234", null, "mayo.org", PortalType.ADMIN
			))
		);
	}

	@Test
	void registerPatient_succeedsWhenPortalAllowsSelfRegistrationAndRejectsWhenDisabled() {
		Tenant mayo = Tenant.builder()
			.id(UUID.randomUUID())
			.tenantCode("mayo-clinic")
			.domain("mayo.org")
			.active(true)
			.build();
		when(tenantRepository.findByDomainIgnoreCase("mayo.org")).thenReturn(Optional.of(mayo));
		when(tenantRepository.findByTenantCodeIgnoreCase("mayo-clinic")).thenReturn(Optional.of(mayo));
		when(userAccountRepository.existsByUsernameIgnoreCase("john.doe")).thenReturn(false);
		when(userAccountRepository.existsByEmailIgnoreCase("john@example.com")).thenReturn(false);
		when(passwordEncoder.encode("Secret@123")).thenReturn("bcrypt-hash");
		when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(inv -> {
			UserAccount u = inv.getArgument(0);
			u.setId(UUID.randomUUID());
			return u;
		});

		when(adminBootstrapClient.resolvePortal(PortalType.PATIENT, "mayo-clinic")).thenReturn(Optional.of(
			new AdminPublicBrandingFeignClient.PortalBrandingSnapshot(
				"mayo-clinic", "PATIENT", true, "Mayo Clinic", "Mayo Patient Portal", "https://patient.mayo.org",
				new TenantBootstrapResult.PortalSummary("PATIENT", true, true, "Mayo Patient Portal", "https://patient.mayo.org")
			)
		));

		UserResponse created = authService.registerPatient(new PatientRegistrationRequest(
			null, "mayo.org", "john.doe", "John@Example.com", "Secret@123", "John Doe"
		));
		assertEquals(Role.PATIENT, created.role());
		assertEquals("mayo-clinic", created.tenantId());
		assertEquals("john@example.com", created.email());

		when(adminBootstrapClient.resolvePortal(PortalType.PATIENT, "mayo-clinic")).thenReturn(Optional.of(
			new AdminPublicBrandingFeignClient.PortalBrandingSnapshot(
				"mayo-clinic", "PATIENT", true, "Mayo Clinic", "Mayo Patient Portal", "https://patient.mayo.org",
				new TenantBootstrapResult.PortalSummary("PATIENT", true, false, "Mayo Patient Portal", "https://patient.mayo.org")
			)
		));

		assertThrows(
			ForbiddenOperationException.class,
			() -> authService.registerPatient(new PatientRegistrationRequest(
				null, "mayo.org", "john.doe2", "john2@example.com", "Secret@123", "John Doe 2"
			))
		);
	}
}
