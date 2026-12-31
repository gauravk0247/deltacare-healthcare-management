package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.client.AdminBootstrapClient;
import com.discovery.healthcare.auth.config.KeycloakProperties;
import com.discovery.healthcare.auth.dto.request.CreateAdminRequest;
import com.discovery.healthcare.auth.dto.request.CreatePatientAccountRequest;
import com.discovery.healthcare.auth.dto.request.ForgotPasswordRequest;
import com.discovery.healthcare.auth.dto.request.LoginRequest;
import com.discovery.healthcare.auth.dto.request.SetPasswordRequest;
import com.discovery.healthcare.auth.dto.response.InviteActionResponse;
import com.discovery.healthcare.auth.dto.response.PasswordTokenValidationResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.entity.PasswordActionToken;
import com.discovery.healthcare.auth.entity.PasswordActionType;
import com.discovery.healthcare.auth.entity.PortalType;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.Tenant;
import com.discovery.healthcare.auth.entity.UserAccount;
import com.discovery.healthcare.auth.exception.ForbiddenOperationException;
import com.discovery.healthcare.auth.mapper.UserMapper;
import com.discovery.healthcare.auth.repository.AdminQueryRepository;
import com.discovery.healthcare.auth.repository.PasswordActionTokenQueryRepository;
import com.discovery.healthcare.auth.repository.PasswordActionTokenRepository;
import com.discovery.healthcare.auth.repository.TenantRepository;
import com.discovery.healthcare.auth.repository.UserAccountRepository;
import com.discovery.healthcare.auth.service.KeycloakIdentityService;
import com.discovery.healthcare.auth.service.PasswordTokenService;
import com.discovery.healthcare.auth.tenant.TenantContext;
import com.discovery.healthcare.auth.tenant.TenantTransactionExecutor;
import com.discovery.healthcare.auth.util.PasswordGenerator;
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
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
class PasswordFlowTest {

	@Mock
	private UserAccountRepository userAccountRepository;
	@Mock
	private TenantRepository tenantRepository;
	@Mock
	private AdminQueryRepository adminQueryRepository;
	@Mock
	private PasswordActionTokenRepository tokenRepository;
	@Mock
	private PasswordActionTokenQueryRepository tokenQueryRepository;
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
	private AdminManagementServiceImpl adminService;

	@BeforeEach
	void setUp() {
		TenantContext.clear();
		PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
		lenient().when(txManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
		TenantTransactionExecutor tenantTx = new TenantTransactionExecutor(txManager);
		KeycloakProperties keycloakEnabled = new KeycloakProperties(
			true, "http://localhost:8090", "deltacare", "client", "secret",
			"master", "admin-cli", "admin", "admin"
		);
		UserMapper userMapper = new UserMapper();

		authService = new AuthServiceImpl(
			userAccountRepository,
			tenantRepository,
			tokenRepository,
			tokenQueryRepository,
			tenantTx,
			keycloakIdentityService,
			keycloakEnabled,
			adminBootstrapClient,
			passwordTokenService,
			passwordEncoder,
			jwtDecoder,
			userMapper
		);
		adminService = new AdminManagementServiceImpl(
			userAccountRepository,
			tenantRepository,
			adminQueryRepository,
			tokenRepository,
			tenantTx,
			keycloakIdentityService,
			keycloakEnabled,
			passwordTokenService,
			passwordEncoder,
			userMapper
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void createUser_withoutPassword_sendsInviteAndMarksPasswordUnset() {
		TenantContext.setTenantId("mayo");
		Authentication adminAuth = new UsernamePasswordAuthenticationToken(
			"mayo_admin", "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
		);
		Tenant tenant = Tenant.builder().id(UUID.randomUUID()).tenantCode("mayo").keycloakOrgId("org-1").active(true).build();
		UserAccount actor = UserAccount.builder().id(UUID.randomUUID()).tenantId("mayo").username("mayo_admin").role(Role.ADMIN).build();

		when(tenantRepository.findByTenantCodeIgnoreCase("mayo")).thenReturn(Optional.of(tenant));
		when(userAccountRepository.findByUsernameIgnoreCaseAndDeletedFalse("mayo_admin")).thenReturn(Optional.of(actor));
		when(userAccountRepository.existsByUsernameIgnoreCase("dr.smith")).thenReturn(false);
		when(userAccountRepository.existsByEmailIgnoreCase("smith@mayo.org")).thenReturn(false);
		when(passwordEncoder.encode(any())).thenReturn("hashed-placeholder");
		when(keycloakIdentityService.createUser(eq("mayo"), eq("org-1"), eq("dr.smith"), eq("smith@mayo.org"), eq("Dr Smith"), any(), eq(Role.PROVIDER), eq(false)))
			.thenReturn("kc-provider-1");
		when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(inv -> {
			UserAccount u = inv.getArgument(0);
			if (u.getId() == null) {
				u.setId(UUID.randomUUID());
			}
			return u;
		});
		when(passwordTokenService.sendSetPasswordInvite(any(UserAccount.class))).thenReturn(true);

		UserResponse created = adminService.createUser(
			new CreateAdminRequest("dr.smith", "smith@mayo.org", null, "Dr Smith", Role.PROVIDER, "mayo", null),
			adminAuth
		);

		assertFalse(created.passwordSet());
		assertFalse(created.emailVerified());
		assertNotNull(created.inviteSentAt());
		assertEquals(Role.PROVIDER, created.role());
		verify(passwordTokenService).sendSetPasswordInvite(any(UserAccount.class));
	}

	@Test
	void provisionPatientAccount_byProvider_forcesPatientRoleAndDerivesUsername() {
		TenantContext.setTenantId("mayo");
		Authentication providerAuth = new UsernamePasswordAuthenticationToken(
			"dr.smith", "n/a", List.of(new SimpleGrantedAuthority("ROLE_PROVIDER"))
		);
		Tenant tenant = Tenant.builder().id(UUID.randomUUID()).tenantCode("mayo").keycloakOrgId("org-1").active(true).build();
		UserAccount actor = UserAccount.builder().id(UUID.randomUUID()).tenantId("mayo").username("dr.smith").role(Role.PROVIDER).build();

		when(tenantRepository.findByTenantCodeIgnoreCase("mayo")).thenReturn(Optional.of(tenant));
		when(userAccountRepository.findByUsernameIgnoreCaseAndDeletedFalse("dr.smith")).thenReturn(Optional.of(actor));
		when(userAccountRepository.existsByUsernameIgnoreCase("jane.doe")).thenReturn(false);
		when(userAccountRepository.existsByEmailIgnoreCase("jane.doe@example.com")).thenReturn(false);
		when(passwordEncoder.encode(any())).thenReturn("hashed-placeholder");
		when(keycloakIdentityService.createUser(eq("mayo"), eq("org-1"), eq("jane.doe"), eq("jane.doe@example.com"), eq("Jane Doe"), any(), eq(Role.PATIENT), eq(false)))
			.thenReturn("kc-patient-1");
		when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(inv -> {
			UserAccount u = inv.getArgument(0);
			if (u.getId() == null) {
				u.setId(UUID.randomUUID());
			}
			return u;
		});
		when(passwordTokenService.sendSetPasswordInvite(any(UserAccount.class))).thenReturn(true);

		UserResponse created = adminService.provisionPatientAccount(
			new CreatePatientAccountRequest(null, "jane.doe@example.com", null, "Jane Doe", "mayo", null),
			providerAuth
		);

		assertEquals("jane.doe", created.username());
		assertEquals(Role.PATIENT, created.role());
		assertFalse(created.passwordSet());
		assertNotNull(created.inviteSentAt());
	}

	@Test
	void resendPatientInvite_rejectsNonPatientTarget() {
		TenantContext.setTenantId("mayo");
		Authentication providerAuth = new UsernamePasswordAuthenticationToken(
			"dr.smith", "n/a", List.of(new SimpleGrantedAuthority("ROLE_PROVIDER"))
		);
		UUID otherProviderId = UUID.randomUUID();
		UserAccount target = UserAccount.builder()
			.id(otherProviderId).tenantId("mayo").username("dr.jones").role(Role.PROVIDER).enabled(true).build();
		when(userAccountRepository.findByIdAndDeletedFalse(otherProviderId)).thenReturn(Optional.of(target));

		assertThrows(ForbiddenOperationException.class, () ->
			adminService.resendPatientInvite(otherProviderId, "mayo", providerAuth)
		);
		verify(passwordTokenService, never()).sendSetPasswordInvite(any());
	}

	@Test
	void login_rejectsUserWhosePasswordHasNotBeenSet() {
		Tenant tenant = Tenant.builder().id(UUID.randomUUID()).tenantCode("mayo").active(true).build();
		UserAccount pendingUser = UserAccount.builder()
			.id(UUID.randomUUID()).tenantId("mayo").username("jane.doe").email("jane@example.com")
			.passwordHash("hashed").role(Role.PATIENT).enabled(true).passwordSet(false).build();

		when(tenantRepository.findByTenantCodeIgnoreCase("mayo")).thenReturn(Optional.of(tenant));
		when(adminBootstrapClient.resolvePortal(PortalType.PATIENT, "mayo")).thenReturn(Optional.empty());
		when(userAccountRepository.findActiveByUsernameOrEmail("jane.doe", "jane.doe"))
			.thenReturn(Optional.of(pendingUser));

		ForbiddenOperationException ex = assertThrows(ForbiddenOperationException.class, () ->
			authService.login(new LoginRequest("jane.doe", "AnyPass@123", "mayo", null, PortalType.PATIENT))
		);
		assertTrue(ex.getMessage().contains("Password has not been set yet"));
	}

	@Test
	void validateAndSetPasswordWithToken_updatesKeycloakAndDbAndSendsConfirmation() {
		String rawToken = PasswordGenerator.generateActionToken();
		String hash = PasswordGenerator.sha256Hex(rawToken);
		UUID userId = UUID.randomUUID();
		PasswordActionToken token = PasswordActionToken.builder()
			.id(UUID.randomUUID()).tenantId("mayo").userId(userId).tokenHash(hash)
			.actionType(PasswordActionType.SET_PASSWORD).portalType(PortalType.PATIENT)
			.expiresAt(Instant.now().plus(1, ChronoUnit.HOURS)).build();
		UserAccount user = UserAccount.builder()
			.id(userId).tenantId("mayo").keycloakUserId("kc-pat-1").username("jane.doe")
			.email("jane.doe@example.com").fullName("Jane Doe").role(Role.PATIENT)
			.enabled(true).passwordSet(false).emailVerified(false).build();

		when(tokenQueryRepository.findByTokenHashCrossTenant(hash)).thenReturn(Optional.of(token));
		when(userAccountRepository.findByIdAndDeletedFalse(userId)).thenReturn(Optional.of(user));
		when(passwordEncoder.encode("NewStrong@123")).thenReturn("bcrypt-new");
		when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

		PasswordTokenValidationResponse validation = authService.validatePasswordToken(rawToken);
		assertTrue(validation.valid());
		assertEquals("j***@example.com", validation.maskedEmail());
		assertEquals(PortalType.PATIENT, validation.portalType());

		authService.setPasswordWithToken(new SetPasswordRequest(rawToken, "NewStrong@123", "NewStrong@123"));

		ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
		verify(userAccountRepository).save(captor.capture());
		assertTrue(captor.getValue().isPasswordSet());
		assertTrue(captor.getValue().isEmailVerified());
		assertEquals("bcrypt-new", captor.getValue().getPasswordHash());
		verify(keycloakIdentityService).resetPassword("kc-pat-1", "NewStrong@123");
		verify(keycloakIdentityService).updateEmailVerified("kc-pat-1", true);
		verify(tokenRepository).invalidateAllOpenTokensByUser(eq(userId), any(Instant.class));
		verify(passwordTokenService).sendPasswordChangedConfirmation(user, PortalType.PATIENT);
	}

	@Test
	void forgotPassword_ignoresUnknownUserWithoutThrowing() {
		Tenant tenant = Tenant.builder().id(UUID.randomUUID()).tenantCode("mayo").active(true).build();
		when(tenantRepository.findByTenantCodeIgnoreCase("mayo")).thenReturn(Optional.of(tenant));
		when(userAccountRepository.findActiveByUsernameOrEmail("ghost@mayo.org", "ghost@mayo.org"))
			.thenReturn(Optional.empty());

		authService.forgotPassword(new ForgotPasswordRequest("ghost@mayo.org", "mayo", null, PortalType.PROVIDER));
		verify(passwordTokenService, never()).sendPasswordReset(any(), any());
	}

	@Test
	void resendAdminInvite_updatesInviteTimestampWhenSent() {
		TenantContext.setTenantId("mayo");
		Authentication superAdmin = new UsernamePasswordAuthenticationToken(
			"superadmin", "n/a", List.of(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"))
		);
		UUID adminId = UUID.randomUUID();
		UserAccount admin = UserAccount.builder()
			.id(adminId).tenantId("mayo").username("mayo_admin").email("admin@mayo.org")
			.role(Role.ADMIN).enabled(true).passwordSet(false).build();

		when(adminQueryRepository.findByIdCrossTenant(adminId)).thenReturn(Optional.of(admin));
		when(userAccountRepository.findByIdAndDeletedFalse(adminId)).thenReturn(Optional.of(admin));
		when(passwordTokenService.sendSetPasswordInvite(admin)).thenReturn(true);
		when(passwordTokenService.resolvePortalForRole(Role.ADMIN)).thenReturn(PortalType.ADMIN);
		when(userAccountRepository.save(admin)).thenReturn(admin);

		InviteActionResponse res = adminService.resendAdminInvite(adminId, null, superAdmin);
		assertTrue(res.emailSent());
		assertNotNull(res.inviteSentAt());
		assertEquals(PortalType.ADMIN, res.portalType());
	}
}
