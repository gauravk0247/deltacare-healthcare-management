package com.discovery.healthcare.provider.service.impl;

import com.discovery.healthcare.provider.client.AdminBrandingFeignClient;
import com.discovery.healthcare.provider.client.AuthUserFeignClient;
import com.discovery.healthcare.provider.dto.request.AvailabilitySlotRequest;
import com.discovery.healthcare.provider.dto.request.CreateProviderRequest;
import com.discovery.healthcare.provider.dto.request.UpdateProviderRequest;
import com.discovery.healthcare.provider.dto.response.ApiResponse;
import com.discovery.healthcare.provider.dto.response.AvailabilitySlotResponse;
import com.discovery.healthcare.provider.dto.response.InviteActionResponse;
import com.discovery.healthcare.provider.dto.response.PageResponse;
import com.discovery.healthcare.provider.dto.response.PortalBrandingInfo;
import com.discovery.healthcare.provider.dto.response.ProviderDashboardSummaryResponse;
import com.discovery.healthcare.provider.dto.response.ProviderPortalContextResponse;
import com.discovery.healthcare.provider.dto.response.ProviderResponse;
import com.discovery.healthcare.provider.entity.Provider;
import com.discovery.healthcare.provider.entity.ProviderAvailability;
import com.discovery.healthcare.provider.exception.DuplicateResourceException;
import com.discovery.healthcare.provider.exception.ForbiddenOperationException;
import com.discovery.healthcare.provider.exception.ResourceNotFoundException;
import com.discovery.healthcare.provider.mapper.ProviderMapper;
import com.discovery.healthcare.provider.repository.ProviderAvailabilityRepository;
import com.discovery.healthcare.provider.repository.ProviderRepository;
import com.discovery.healthcare.provider.service.ProviderService;
import com.discovery.healthcare.provider.tenant.TenantAccessGuard;
import com.discovery.healthcare.provider.tenant.TenantContext;
import com.discovery.healthcare.provider.tenant.TenantTransactionExecutor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProviderServiceImpl implements ProviderService {

	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
		"createdAt", "updatedAt", "firstName", "lastName", "specialty", "providerCode"
	);

	private final ProviderRepository providerRepository;
	private final ProviderAvailabilityRepository availabilityRepository;
	private final TenantTransactionExecutor tenantTx;
	private final TenantAccessGuard tenantAccessGuard;
	private final ProviderMapper providerMapper;
	private final AdminBrandingFeignClient adminBrandingFeignClient;
	private final AuthUserFeignClient authUserFeignClient;

	@Override
	public ProviderResponse createProvider(CreateProviderRequest request, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(request.tenantId(), authentication);
		if (TenantContext.PLATFORM_TENANT_ID.equals(targetTenant)) {
			throw new ForbiddenOperationException("Providers must belong to a specific hospital tenant");
		}

		UUID authUserId = request.authUserId();
		String username = trimOrNull(request.username());

		if (Boolean.TRUE.equals(request.provisionLoginAccount())) {
			String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
			if (username == null) {
				username = deriveUsernameFromEmail(normalizedEmail);
			}
			String normalizedPassword = (request.password() != null && !request.password().isBlank())
				? request.password()
				: null;
			Boolean sendInvite = request.sendInviteEmail() != null
				? request.sendInviteEmail()
				: (normalizedPassword == null);
			String fullName = (request.firstName().trim() + " " + request.lastName().trim()).trim();
			ApiResponse<AuthUserFeignClient.AuthUserSummary> authRes = authUserFeignClient.createUser(
				new AuthUserFeignClient.CreateAuthUserPayload(
					username,
					normalizedEmail,
					normalizedPassword,
					fullName,
					"PROVIDER",
					targetTenant,
					sendInvite
				)
			);
			if (authRes != null && authRes.data() != null) {
				authUserId = authRes.data().id();
				username = authRes.data().username();
			}
		}

		final UUID resolvedAuthUserId = authUserId;
		final String resolvedUsername = username;

		return tenantTx.write(targetTenant, () -> {
			String code = request.providerCode().trim().toUpperCase(Locale.ROOT);
			String email = request.email().trim().toLowerCase(Locale.ROOT);

			if (providerRepository.existsByProviderCodeIgnoreCase(code)) {
				throw new DuplicateResourceException("Provider code already exists in tenant: " + code);
			}
			if (providerRepository.existsByEmailIgnoreCase(email)) {
				throw new DuplicateResourceException("Provider email already exists in tenant: " + email);
			}

			Provider provider = Provider.builder()
				.tenantId(targetTenant)
				.authUserId(resolvedAuthUserId)
				.username(resolvedUsername)
				.providerCode(code)
				.npiNumber(trimOrNull(request.npiNumber()))
				.firstName(request.firstName().trim())
				.lastName(request.lastName().trim())
				.email(email)
				.phone(trimOrNull(request.phone()))
				.providerType(request.providerType())
				.specialty(request.specialty().trim())
				.credentials(trimOrNull(request.credentials()))
				.licenseNumber(trimOrNull(request.licenseNumber()))
				.licenseState(trimOrNull(request.licenseState()))
				.facilityId(request.facilityId())
				.department(trimOrNull(request.department()))
				.bio(trimOrNull(request.bio()))
				.consultationFee(request.consultationFee())
				.acceptingNewPatients(request.acceptingNewPatients() == null || request.acceptingNewPatients())
				.telehealthEnabled(request.telehealthEnabled() == null || request.telehealthEnabled())
				.active(true)
				.deleted(false)
				.build();

			return providerMapper.toDto(providerRepository.save(provider));
		});
	}

	@Override
	public PageResponse<ProviderResponse> listProviders(
		String tenantId,
		Boolean active,
		Boolean acceptingNewPatients,
		UUID facilityId,
		String specialty,
		String search,
		boolean includeDeleted,
		int page,
		int size,
		String sortBy,
		String sortDir,
		Authentication authentication
	) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		Pageable pageable = buildPageable(page, size, sortBy, sortDir);
		String normalizedSpecialty = trimOrNull(specialty);
		String normalizedSearch = trimOrNull(search);

		return tenantTx.read(targetTenant, () -> {
			Page<Provider> result = providerRepository.searchProviders(
				includeDeleted, active, acceptingNewPatients, facilityId, normalizedSpecialty, normalizedSearch, pageable
			);
			return PageResponse.from(result.map(providerMapper::toDto));
		});
	}

	@Override
	public PageResponse<ProviderResponse> listPublicProviders(
		String tenantCode,
		String specialty,
		UUID facilityId,
		Boolean telehealthEnabled,
		String search,
		int page,
		int size
	) {
		if (tenantCode == null || tenantCode.isBlank()) {
			throw new IllegalArgumentException("tenantCode is required");
		}
		String normalizedTenant = TenantContext.normalize(tenantCode);
		Pageable pageable = buildPageable(page, size, "lastName", "asc");
		String normalizedSpecialty = trimOrNull(specialty);
		String normalizedSearch = trimOrNull(search);

		return tenantTx.read(normalizedTenant, () -> {
			Page<Provider> result = providerRepository.searchProviders(
				false, true, true, facilityId, normalizedSpecialty, normalizedSearch, pageable
			);
			List<ProviderResponse> filtered = result.getContent().stream()
				.filter(p -> telehealthEnabled == null || p.isTelehealthEnabled() == telehealthEnabled)
				.map(providerMapper::toDto)
				.toList();
			return new PageResponse<>(
				filtered,
				result.getNumber(),
				result.getSize(),
				telehealthEnabled == null ? result.getTotalElements() : filtered.size(),
				result.getTotalPages(),
				result.isFirst(),
				result.isLast()
			);
		});
	}

	@Override
	public ProviderResponse getProviderById(UUID id, String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		return tenantTx.read(targetTenant, () -> {
			Provider provider = providerRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException("Provider not found: " + id));
			return providerMapper.toDto(provider);
		});
	}

	@Override
	public ProviderResponse getMyProfile(Authentication authentication) {
		String targetTenant = TenantContext.getTenantId();
		return tenantTx.read(targetTenant, () -> {
			Provider provider = providerRepository.findByUsernameIgnoreCaseAndDeletedFalse(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException(
					"Provider profile not linked for user: " + authentication.getName()
				));
			return providerMapper.toDto(provider);
		});
	}

	@Override
	public ProviderResponse updateMyProfile(UpdateProviderRequest request, Authentication authentication) {
		String targetTenant = TenantContext.getTenantId();
		return tenantTx.write(targetTenant, () -> {
			Provider provider = providerRepository.findByUsernameIgnoreCaseAndDeletedFalse(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException(
					"Provider profile not linked for user: " + authentication.getName()
				));
			applyUpdates(provider, request, false);
			return providerMapper.toDto(providerRepository.save(provider));
		});
	}

	@Override
	public ProviderResponse updateProvider(
		UUID id,
		UpdateProviderRequest request,
		String tenantId,
		Authentication authentication
	) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		return tenantTx.write(targetTenant, () -> {
			Provider provider = providerRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException("Provider not found: " + id));
			applyUpdates(provider, request, true);
			return providerMapper.toDto(providerRepository.save(provider));
		});
	}

	@Override
	public ProviderResponse updateStatus(UUID id, boolean enabled, String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		return tenantTx.write(targetTenant, () -> {
			Provider provider = providerRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException("Provider not found: " + id));
			provider.setActive(enabled);
			return providerMapper.toDto(providerRepository.save(provider));
		});
	}

	@Override
	public InviteActionResponse resendProviderInvite(UUID id, String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		Provider provider = tenantTx.read(targetTenant, () ->
			providerRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException("Provider not found: " + id))
		);
		if (provider.getAuthUserId() == null) {
			throw new IllegalArgumentException(
				"Provider does not have a linked login account yet. Provision a login account first."
			);
		}
		ApiResponse<InviteActionResponse> res = authUserFeignClient.resendInvite(provider.getAuthUserId(), targetTenant);
		if (res == null || res.data() == null) {
			throw new IllegalStateException("Empty response from auth-service while resending provider invite");
		}
		return res.data();
	}

	@Override
	public void deleteProvider(UUID id, String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		tenantTx.writeVoid(targetTenant, () -> {
			Provider provider = providerRepository.findByIdAndDeletedFalse(id)
				.orElseThrow(() -> new ResourceNotFoundException("Provider not found: " + id));
			provider.setDeleted(true);
			provider.setActive(false);
			provider.setDeletedAt(Instant.now());
			providerRepository.save(provider);
		});
	}

	@Override
	public List<AvailabilitySlotResponse> getAvailability(UUID providerId, String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		return tenantTx.read(targetTenant, () -> {
			ensureProviderExists(providerId);
			return availabilityRepository.findAllByProviderIdOrderByDayOfWeekAscStartTimeAsc(providerId)
				.stream()
				.map(providerMapper::toSlotDto)
				.toList();
		});
	}

	@Override
	public List<AvailabilitySlotResponse> replaceAvailability(
		UUID providerId,
		List<AvailabilitySlotRequest> slots,
		String tenantId,
		Authentication authentication
	) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		return tenantTx.write(targetTenant, () -> {
			Provider provider = ensureProviderExists(providerId);
			assertCanManageProvider(provider, authentication);

			for (AvailabilitySlotRequest slot : slots) {
				if (slot.startTime().compareTo(slot.endTime()) >= 0) {
					throw new IllegalArgumentException(
						"startTime must be before endTime for " + slot.dayOfWeek()
					);
				}
			}

			availabilityRepository.deleteAllByProviderId(providerId);
			List<ProviderAvailability> saved = slots.stream()
				.map(slot -> ProviderAvailability.builder()
					.tenantId(targetTenant)
					.providerId(providerId)
					.dayOfWeek(slot.dayOfWeek())
					.startTime(slot.startTime())
					.endTime(slot.endTime())
					.slotDurationMinutes(slot.slotDurationMinutes() != null ? slot.slotDurationMinutes() : 30)
					.telehealthAllowed(slot.telehealthAllowed() == null || slot.telehealthAllowed())
					.active(slot.active() == null || slot.active())
					.build())
				.map(availabilityRepository::save)
				.toList();

			return saved.stream().map(providerMapper::toSlotDto).toList();
		});
	}

	@Override
	public void deleteAvailabilitySlot(UUID providerId, UUID slotId, String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		tenantTx.writeVoid(targetTenant, () -> {
			Provider provider = ensureProviderExists(providerId);
			assertCanManageProvider(provider, authentication);

			ProviderAvailability slot = availabilityRepository.findByIdAndProviderId(slotId, providerId)
				.orElseThrow(() -> new ResourceNotFoundException("Availability slot not found: " + slotId));
			availabilityRepository.delete(slot);
		});
	}

	@Override
	public ProviderDashboardSummaryResponse getDashboardSummary(String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		return tenantTx.read(targetTenant, () -> buildSummary(targetTenant));
	}

	@Override
	public ProviderPortalContextResponse getPortalContext(String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		PortalBrandingInfo branding = fetchPortalBranding(targetTenant);

		return tenantTx.read(targetTenant, () -> {
			ProviderResponse profile = providerRepository
				.findByUsernameIgnoreCaseAndDeletedFalse(authentication.getName())
				.map(providerMapper::toDto)
				.orElse(null);
			ProviderDashboardSummaryResponse summary = buildSummary(targetTenant);
			return new ProviderPortalContextResponse(
				targetTenant,
				authentication.getName(),
				branding,
				profile,
				summary
			);
		});
	}

	private ProviderDashboardSummaryResponse buildSummary(String tenantId) {
		long total = providerRepository.countByDeletedFalse();
		long active = providerRepository.countByActiveTrueAndDeletedFalse();
		long accepting = providerRepository.countByAcceptingNewPatientsTrueAndActiveTrueAndDeletedFalse();
		long telehealth = providerRepository.countByTelehealthEnabledTrueAndActiveTrueAndDeletedFalse();

		Map<String, Long> bySpecialty = providerRepository.findAllByDeletedFalse().stream()
			.collect(Collectors.groupingBy(
				Provider::getSpecialty,
				LinkedHashMap::new,
				Collectors.counting()
			));

		return new ProviderDashboardSummaryResponse(tenantId, total, active, accepting, telehealth, bySpecialty);
	}

	private PortalBrandingInfo fetchPortalBranding(String tenantCode) {
		try {
			ApiResponse<PortalBrandingInfo> res = adminBrandingFeignClient.resolvePortal("PROVIDER", tenantCode);
			return res != null ? res.data() : null;
		} catch (RuntimeException ex) {
			log.warn("Could not load PROVIDER white-label branding for tenant '{}': {}", tenantCode, ex.getMessage());
			return null;
		}
	}

	private Provider ensureProviderExists(UUID providerId) {
		return providerRepository.findByIdAndDeletedFalse(providerId)
			.orElseThrow(() -> new ResourceNotFoundException("Provider not found: " + providerId));
	}

	private void assertCanManageProvider(Provider provider, Authentication authentication) {
		if (tenantAccessGuard.isAdminOrSuperAdmin(authentication)) {
			return;
		}
		if (provider.getUsername() != null && provider.getUsername().equalsIgnoreCase(authentication.getName())) {
			return;
		}
		throw new ForbiddenOperationException("You are not authorized to modify another provider's schedule");
	}

	private void applyUpdates(Provider provider, UpdateProviderRequest request, boolean adminFields) {
		if (request.email() != null && !request.email().isBlank()) {
			String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
			if (!normalizedEmail.equalsIgnoreCase(provider.getEmail())
				&& providerRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, provider.getId())) {
				throw new DuplicateResourceException("Provider email already exists in tenant: " + normalizedEmail);
			}
			provider.setEmail(normalizedEmail);
		}
		if (request.firstName() != null && !request.firstName().isBlank()) {
			provider.setFirstName(request.firstName().trim());
		}
		if (request.lastName() != null && !request.lastName().isBlank()) {
			provider.setLastName(request.lastName().trim());
		}
		if (request.phone() != null) {
			provider.setPhone(trimOrNull(request.phone()));
		}
		if (request.bio() != null) {
			provider.setBio(trimOrNull(request.bio()));
		}
		if (request.acceptingNewPatients() != null) {
			provider.setAcceptingNewPatients(request.acceptingNewPatients());
		}
		if (request.telehealthEnabled() != null) {
			provider.setTelehealthEnabled(request.telehealthEnabled());
		}
		if (adminFields) {
			if (request.npiNumber() != null) {
				provider.setNpiNumber(trimOrNull(request.npiNumber()));
			}
			if (request.providerType() != null) {
				provider.setProviderType(request.providerType());
			}
			if (request.specialty() != null && !request.specialty().isBlank()) {
				provider.setSpecialty(request.specialty().trim());
			}
			if (request.credentials() != null) {
				provider.setCredentials(trimOrNull(request.credentials()));
			}
			if (request.licenseNumber() != null) {
				provider.setLicenseNumber(trimOrNull(request.licenseNumber()));
			}
			if (request.licenseState() != null) {
				provider.setLicenseState(trimOrNull(request.licenseState()));
			}
			if (request.facilityId() != null) {
				provider.setFacilityId(request.facilityId());
			}
			if (request.department() != null) {
				provider.setDepartment(trimOrNull(request.department()));
			}
			if (request.consultationFee() != null) {
				provider.setConsultationFee(request.consultationFee());
			}
			if (request.active() != null) {
				provider.setActive(request.active());
			}
		}
	}

	private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 100);
		String safeSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
		Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
		return PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortBy));
	}

	private String trimOrNull(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

	private String deriveUsernameFromEmail(String email) {
		String localPart = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
		String cleaned = localPart.replaceAll("[^a-zA-Z0-9._-]", "").toLowerCase(Locale.ROOT);
		if (cleaned.length() < 3) {
			return cleaned + "_" + UUID.randomUUID().toString().substring(0, 6);
		}
		return cleaned;
	}
}
