package com.discovery.healthcare.patient.service.impl;

import com.discovery.healthcare.patient.client.AdminBrandingFeignClient;
import com.discovery.healthcare.patient.client.AuthUserFeignClient;
import com.discovery.healthcare.patient.client.ProviderFeignClient;
import com.discovery.healthcare.patient.dto.request.CreateAppointmentRequest;
import com.discovery.healthcare.patient.dto.request.CreatePatientRequest;
import com.discovery.healthcare.patient.dto.request.UpdateAppointmentStatusRequest;
import com.discovery.healthcare.patient.dto.request.UpdatePatientRequest;
import com.discovery.healthcare.patient.dto.response.ApiResponse;
import com.discovery.healthcare.patient.dto.response.AppointmentResponse;
import com.discovery.healthcare.patient.dto.response.InviteActionResponse;
import com.discovery.healthcare.patient.dto.response.PageResponse;
import com.discovery.healthcare.patient.dto.response.PatientDashboardSummaryResponse;
import com.discovery.healthcare.patient.dto.response.PatientPortalContextResponse;
import com.discovery.healthcare.patient.dto.response.PatientResponse;
import com.discovery.healthcare.patient.dto.response.PortalBrandingInfo;
import com.discovery.healthcare.patient.entity.AppointmentStatus;
import com.discovery.healthcare.patient.entity.Gender;
import com.discovery.healthcare.patient.entity.Patient;
import com.discovery.healthcare.patient.entity.PatientAppointment;
import com.discovery.healthcare.patient.exception.DuplicateResourceException;
import com.discovery.healthcare.patient.exception.ForbiddenOperationException;
import com.discovery.healthcare.patient.exception.ResourceNotFoundException;
import com.discovery.healthcare.patient.mapper.PatientMapper;
import com.discovery.healthcare.patient.repository.PatientAppointmentRepository;
import com.discovery.healthcare.patient.repository.PatientRepository;
import com.discovery.healthcare.patient.service.PatientService;
import com.discovery.healthcare.patient.tenant.TenantAccessGuard;
import com.discovery.healthcare.patient.tenant.TenantContext;
import com.discovery.healthcare.patient.tenant.TenantTransactionExecutor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PatientServiceImpl implements PatientService {

	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
		"createdAt", "updatedAt", "firstName", "lastName", "mrn"
	);
	private static final List<AppointmentStatus> UPCOMING_STATUSES = List.of(
		AppointmentStatus.SCHEDULED, AppointmentStatus.CONFIRMED, AppointmentStatus.CHECKED_IN
	);

	private final PatientRepository patientRepository;
	private final PatientAppointmentRepository appointmentRepository;
	private final TenantTransactionExecutor tenantTx;
	private final TenantAccessGuard tenantAccessGuard;
	private final PatientMapper patientMapper;
	private final AdminBrandingFeignClient adminBrandingFeignClient;
	private final AuthUserFeignClient authUserFeignClient;
	private final ProviderFeignClient providerFeignClient;

	@Override
	public PatientResponse createPatient(CreatePatientRequest request, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(request.tenantId(), authentication);
		if (TenantContext.PLATFORM_TENANT_ID.equals(targetTenant)) {
			throw new ForbiddenOperationException("Patients must belong to a specific hospital tenant");
		}

		UUID authUserId = request.authUserId();
		String username = trimOrNull(request.username());

		if (Boolean.TRUE.equals(request.provisionLoginAccount())) {
			String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
			String normalizedPassword = (request.password() != null && !request.password().isBlank())
				? request.password()
				: null;
			Boolean sendInvite = request.sendInviteEmail() != null
				? request.sendInviteEmail()
				: (normalizedPassword == null);
			String fullName = (request.firstName().trim() + " " + request.lastName().trim()).trim();
			ApiResponse<AuthUserFeignClient.AuthUserSummary> authRes = authUserFeignClient.createPatientUser(
				new AuthUserFeignClient.CreatePatientUserPayload(
					username,
					normalizedEmail,
					normalizedPassword,
					fullName,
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
			String email = request.email().trim().toLowerCase(Locale.ROOT);
			String mrn = (request.mrn() != null && !request.mrn().isBlank())
				? request.mrn().trim().toUpperCase(Locale.ROOT)
				: generateMrn(targetTenant);

			if (patientRepository.existsByMrnIgnoreCase(mrn)) {
				throw new DuplicateResourceException("MRN already exists in tenant: " + mrn);
			}
			if (patientRepository.existsByEmailIgnoreCase(email)) {
				throw new DuplicateResourceException("Patient email already exists in tenant: " + email);
			}

			Patient patient = Patient.builder()
				.tenantId(targetTenant)
				.authUserId(resolvedAuthUserId)
				.username(resolvedUsername)
				.mrn(mrn)
				.firstName(request.firstName().trim())
				.lastName(request.lastName().trim())
				.dateOfBirth(request.dateOfBirth())
				.gender(request.gender())
				.email(email)
				.phone(trimOrNull(request.phone()))
				.bloodGroup(trimOrNull(request.bloodGroup()))
				.addressLine1(trimOrNull(request.addressLine1()))
				.addressLine2(trimOrNull(request.addressLine2()))
				.city(trimOrNull(request.city()))
				.stateCode(trimOrNull(request.stateCode()))
				.postalCode(trimOrNull(request.postalCode()))
				.countryCode(request.countryCode() != null && !request.countryCode().isBlank()
					? request.countryCode().trim().toUpperCase(Locale.ROOT) : "US")
				.emergencyContactName(trimOrNull(request.emergencyContactName()))
				.emergencyContactPhone(trimOrNull(request.emergencyContactPhone()))
				.emergencyContactRelationship(trimOrNull(request.emergencyContactRelationship()))
				.insuranceProvider(trimOrNull(request.insuranceProvider()))
				.insurancePolicyNumber(trimOrNull(request.insurancePolicyNumber()))
				.insuranceGroupNumber(trimOrNull(request.insuranceGroupNumber()))
				.primaryProviderId(request.primaryProviderId())
				.allergies(trimOrNull(request.allergies()))
				.notes(trimOrNull(request.notes()))
				.active(true)
				.deleted(false)
				.build();

			return patientMapper.toDto(patientRepository.save(patient));
		});
	}

	@Override
	public PageResponse<PatientResponse> listPatients(
		String tenantId,
		Boolean active,
		Gender gender,
		UUID primaryProviderId,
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
		String normalizedSearch = trimOrNull(search);

		return tenantTx.read(targetTenant, () -> {
			Page<Patient> result = patientRepository.searchPatients(
				includeDeleted, active, gender, primaryProviderId, normalizedSearch, pageable
			);
			return PageResponse.from(result.map(patientMapper::toDto));
		});
	}

	@Override
	public PatientResponse getPatientById(UUID id, String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		return tenantTx.read(targetTenant, () -> {
			Patient patient = ensurePatientExists(id);
			assertCanReadOrBookForPatient(patient, authentication);
			return patientMapper.toDto(patient);
		});
	}

	@Override
	public PatientResponse getMyProfile(Authentication authentication) {
		String targetTenant = TenantContext.getTenantId();
		return tenantTx.read(targetTenant, () -> {
			Patient patient = findCurrentPatient(authentication);
			return patientMapper.toDto(patient);
		});
	}

	@Override
	public PatientResponse updateMyProfile(UpdatePatientRequest request, Authentication authentication) {
		String targetTenant = TenantContext.getTenantId();
		return tenantTx.write(targetTenant, () -> {
			Patient patient = findCurrentPatient(authentication);
			applyUpdates(patient, request, false);
			return patientMapper.toDto(patientRepository.save(patient));
		});
	}

	@Override
	public PatientResponse updatePatient(
		UUID id,
		UpdatePatientRequest request,
		String tenantId,
		Authentication authentication
	) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		return tenantTx.write(targetTenant, () -> {
			Patient patient = ensurePatientExists(id);
			applyUpdates(patient, request, true);
			return patientMapper.toDto(patientRepository.save(patient));
		});
	}

	@Override
	public PatientResponse updateStatus(UUID id, boolean enabled, String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		return tenantTx.write(targetTenant, () -> {
			Patient patient = ensurePatientExists(id);
			patient.setActive(enabled);
			return patientMapper.toDto(patientRepository.save(patient));
		});
	}

	@Override
	public InviteActionResponse resendPatientInvite(UUID id, String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		Patient patient = tenantTx.read(targetTenant, () -> ensurePatientExists(id));
		if (patient.getAuthUserId() == null) {
			throw new IllegalArgumentException(
				"Patient does not have a linked login account yet. Provision a login account first."
			);
		}
		ApiResponse<InviteActionResponse> res = authUserFeignClient.resendPatientInvite(patient.getAuthUserId(), targetTenant);
		if (res == null || res.data() == null) {
			throw new IllegalStateException("Empty response from auth-service while resending patient invite");
		}
		return res.data();
	}

	@Override
	public void deletePatient(UUID id, String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		tenantTx.writeVoid(targetTenant, () -> {
			Patient patient = ensurePatientExists(id);
			patient.setDeleted(true);
			patient.setActive(false);
			patient.setDeletedAt(Instant.now());
			patientRepository.save(patient);
		});
	}

	@Override
	public AppointmentResponse createAppointment(
		UUID patientId,
		CreateAppointmentRequest request,
		String tenantId,
		Authentication authentication
	) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		validateAppointmentTime(request);

		String resolvedProviderName = resolveProviderName(request.providerId(), request.providerName(), targetTenant);

		return tenantTx.write(targetTenant, () -> {
			Patient patient = ensurePatientExists(patientId);
			assertCanReadOrBookForPatient(patient, authentication);

			PatientAppointment appointment = PatientAppointment.builder()
				.tenantId(targetTenant)
				.patientId(patient.getId())
				.providerId(request.providerId())
				.providerName(resolvedProviderName)
				.facilityId(request.facilityId())
				.appointmentType(request.appointmentType())
				.status(AppointmentStatus.SCHEDULED)
				.scheduledStart(request.scheduledStart())
				.scheduledEnd(request.scheduledEnd())
				.reasonForVisit(trimOrNull(request.reasonForVisit()))
				.clinicalNotes(trimOrNull(request.clinicalNotes()))
				.build();

			return patientMapper.toAppointmentDto(appointmentRepository.save(appointment));
		});
	}

	@Override
	public AppointmentResponse createMyAppointment(CreateAppointmentRequest request, Authentication authentication) {
		String targetTenant = TenantContext.getTenantId();
		validateAppointmentTime(request);

		String resolvedProviderName = resolveProviderName(request.providerId(), request.providerName(), targetTenant);

		return tenantTx.write(targetTenant, () -> {
			Patient patient = findCurrentPatient(authentication);

			PatientAppointment appointment = PatientAppointment.builder()
				.tenantId(targetTenant)
				.patientId(patient.getId())
				.providerId(request.providerId())
				.providerName(resolvedProviderName)
				.facilityId(request.facilityId())
				.appointmentType(request.appointmentType())
				.status(AppointmentStatus.SCHEDULED)
				.scheduledStart(request.scheduledStart())
				.scheduledEnd(request.scheduledEnd())
				.reasonForVisit(trimOrNull(request.reasonForVisit()))
				.build();

			return patientMapper.toAppointmentDto(appointmentRepository.save(appointment));
		});
	}

	@Override
	public PageResponse<AppointmentResponse> listPatientAppointments(
		UUID patientId,
		AppointmentStatus status,
		Instant from,
		Instant to,
		String tenantId,
		int page,
		int size,
		Authentication authentication
	) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
			Sort.by(Sort.Direction.ASC, "scheduledStart"));

		return tenantTx.read(targetTenant, () -> {
			Patient patient = ensurePatientExists(patientId);
			assertCanReadOrBookForPatient(patient, authentication);
			Page<PatientAppointment> result = appointmentRepository.searchAppointments(
				patientId, null, status, from, to, pageable
			);
			return PageResponse.from(result.map(patientMapper::toAppointmentDto));
		});
	}

	@Override
	public PageResponse<AppointmentResponse> listMyAppointments(
		AppointmentStatus status,
		Instant from,
		Instant to,
		int page,
		int size,
		Authentication authentication
	) {
		String targetTenant = TenantContext.getTenantId();
		Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
			Sort.by(Sort.Direction.ASC, "scheduledStart"));

		return tenantTx.read(targetTenant, () -> {
			Patient patient = findCurrentPatient(authentication);
			Page<PatientAppointment> result = appointmentRepository.searchAppointments(
				patient.getId(), null, status, from, to, pageable
			);
			return PageResponse.from(result.map(patientMapper::toAppointmentDto));
		});
	}

	@Override
	public PageResponse<AppointmentResponse> listAppointments(
		UUID providerId,
		AppointmentStatus status,
		Instant from,
		Instant to,
		String tenantId,
		int page,
		int size,
		Authentication authentication
	) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
			Sort.by(Sort.Direction.ASC, "scheduledStart"));

		return tenantTx.read(targetTenant, () -> {
			Page<PatientAppointment> result = appointmentRepository.searchAppointments(
				null, providerId, status, from, to, pageable
			);
			return PageResponse.from(result.map(patientMapper::toAppointmentDto));
		});
	}

	@Override
	public AppointmentResponse updateAppointmentStatus(
		UUID appointmentId,
		UpdateAppointmentStatusRequest request,
		String tenantId,
		Authentication authentication
	) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		return tenantTx.write(targetTenant, () -> {
			PatientAppointment appt = appointmentRepository.findById(appointmentId)
				.orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + appointmentId));

			if (!tenantAccessGuard.isStaffOrClinician(authentication)) {
				Patient patient = findCurrentPatient(authentication);
				if (!appt.getPatientId().equals(patient.getId())) {
					throw new ForbiddenOperationException("You can only manage your own appointments");
				}
				if (request.status() != AppointmentStatus.CANCELLED) {
					throw new ForbiddenOperationException("Patients can only cancel their own appointments");
				}
			}

			appt.setStatus(request.status());
			if (request.cancellationReason() != null) {
				appt.setCancellationReason(trimOrNull(request.cancellationReason()));
			}
			if (request.clinicalNotes() != null && tenantAccessGuard.isStaffOrClinician(authentication)) {
				appt.setClinicalNotes(trimOrNull(request.clinicalNotes()));
			}
			return patientMapper.toAppointmentDto(appointmentRepository.save(appt));
		});
	}

	@Override
	public PatientDashboardSummaryResponse getDashboardSummary(String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		return tenantTx.read(targetTenant, () -> new PatientDashboardSummaryResponse(
			targetTenant,
			patientRepository.countByDeletedFalse(),
			patientRepository.countByActiveTrueAndDeletedFalse(),
			appointmentRepository.countByStatusIn(UPCOMING_STATUSES),
			appointmentRepository.countByStatusIn(List.of(AppointmentStatus.COMPLETED)),
			appointmentRepository.countByStatusIn(List.of(AppointmentStatus.CANCELLED))
		));
	}

	@Override
	public PatientPortalContextResponse getPortalContext(String tenantId, Authentication authentication) {
		String targetTenant = tenantAccessGuard.resolveTargetTenant(tenantId, authentication);
		PortalBrandingInfo branding = fetchPortalBranding(targetTenant);

		return tenantTx.read(targetTenant, () -> {
			Patient patient = patientRepository
				.findByUsernameIgnoreCaseAndDeletedFalse(authentication.getName())
				.orElse(null);
			PatientResponse profile = patient != null ? patientMapper.toDto(patient) : null;
			long upcoming = patient != null
				? appointmentRepository.countByPatientIdAndStatusIn(patient.getId(), UPCOMING_STATUSES)
				: 0L;
			return new PatientPortalContextResponse(
				targetTenant,
				authentication.getName(),
				branding,
				profile,
				upcoming
			);
		});
	}

	private String resolveProviderName(UUID providerId, String fallbackName, String tenantId) {
		if (fallbackName != null && !fallbackName.isBlank()) {
			return fallbackName.trim();
		}
		try {
			ApiResponse<ProviderFeignClient.ProviderSummary> res =
				providerFeignClient.getProviderById(providerId, tenantId);
			if (res != null && res.data() != null && res.data().fullName() != null) {
				return res.data().fullName();
			}
		} catch (RuntimeException ex) {
			log.warn("Could not resolve provider name for {} via provider-service: {}", providerId, ex.getMessage());
		}
		return null;
	}

	private PortalBrandingInfo fetchPortalBranding(String tenantCode) {
		try {
			ApiResponse<PortalBrandingInfo> res = adminBrandingFeignClient.resolvePortal("PATIENT", tenantCode);
			return res != null ? res.data() : null;
		} catch (RuntimeException ex) {
			log.warn("Could not load PATIENT white-label branding for tenant '{}': {}", tenantCode, ex.getMessage());
			return null;
		}
	}

	private void validateAppointmentTime(CreateAppointmentRequest request) {
		if (!request.scheduledStart().isBefore(request.scheduledEnd())) {
			throw new IllegalArgumentException("scheduledStart must be before scheduledEnd");
		}
	}

	private Patient ensurePatientExists(UUID patientId) {
		return patientRepository.findByIdAndDeletedFalse(patientId)
			.orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + patientId));
	}

	private Patient findCurrentPatient(Authentication authentication) {
		return patientRepository.findByUsernameIgnoreCaseAndDeletedFalse(authentication.getName())
			.orElseThrow(() -> new ResourceNotFoundException(
				"Patient profile not linked for user: " + authentication.getName()
			));
	}

	private void assertCanReadOrBookForPatient(Patient patient, Authentication authentication) {
		if (tenantAccessGuard.isStaffOrClinician(authentication)) {
			return;
		}
		if (patient.getUsername() != null && patient.getUsername().equalsIgnoreCase(authentication.getName())) {
			return;
		}
		throw new ForbiddenOperationException("You are not authorized to access another patient's record");
	}

	private void applyUpdates(Patient patient, UpdatePatientRequest request, boolean staffFields) {
		if (request.email() != null && !request.email().isBlank()) {
			String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
			if (!normalizedEmail.equalsIgnoreCase(patient.getEmail())
				&& patientRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, patient.getId())) {
				throw new DuplicateResourceException("Patient email already exists in tenant: " + normalizedEmail);
			}
			patient.setEmail(normalizedEmail);
		}
		if (request.firstName() != null && !request.firstName().isBlank()) {
			patient.setFirstName(request.firstName().trim());
		}
		if (request.lastName() != null && !request.lastName().isBlank()) {
			patient.setLastName(request.lastName().trim());
		}
		if (request.phone() != null) {
			patient.setPhone(trimOrNull(request.phone()));
		}
		if (request.addressLine1() != null) {
			patient.setAddressLine1(trimOrNull(request.addressLine1()));
		}
		if (request.addressLine2() != null) {
			patient.setAddressLine2(trimOrNull(request.addressLine2()));
		}
		if (request.city() != null) {
			patient.setCity(trimOrNull(request.city()));
		}
		if (request.stateCode() != null) {
			patient.setStateCode(trimOrNull(request.stateCode()));
		}
		if (request.postalCode() != null) {
			patient.setPostalCode(trimOrNull(request.postalCode()));
		}
		if (request.countryCode() != null && !request.countryCode().isBlank()) {
			patient.setCountryCode(request.countryCode().trim().toUpperCase(Locale.ROOT));
		}
		if (request.emergencyContactName() != null) {
			patient.setEmergencyContactName(trimOrNull(request.emergencyContactName()));
		}
		if (request.emergencyContactPhone() != null) {
			patient.setEmergencyContactPhone(trimOrNull(request.emergencyContactPhone()));
		}
		if (request.emergencyContactRelationship() != null) {
			patient.setEmergencyContactRelationship(trimOrNull(request.emergencyContactRelationship()));
		}
		if (request.insuranceProvider() != null) {
			patient.setInsuranceProvider(trimOrNull(request.insuranceProvider()));
		}
		if (request.insurancePolicyNumber() != null) {
			patient.setInsurancePolicyNumber(trimOrNull(request.insurancePolicyNumber()));
		}
		if (request.insuranceGroupNumber() != null) {
			patient.setInsuranceGroupNumber(trimOrNull(request.insuranceGroupNumber()));
		}
		if (staffFields) {
			if (request.dateOfBirth() != null) {
				patient.setDateOfBirth(request.dateOfBirth());
			}
			if (request.gender() != null) {
				patient.setGender(request.gender());
			}
			if (request.bloodGroup() != null) {
				patient.setBloodGroup(trimOrNull(request.bloodGroup()));
			}
			if (request.primaryProviderId() != null) {
				patient.setPrimaryProviderId(request.primaryProviderId());
			}
			if (request.allergies() != null) {
				patient.setAllergies(trimOrNull(request.allergies()));
			}
			if (request.notes() != null) {
				patient.setNotes(trimOrNull(request.notes()));
			}
			if (request.active() != null) {
				patient.setActive(request.active());
			}
		}
	}

	private String generateMrn(String tenantCode) {
		String prefix = tenantCode.replaceAll("[^a-zA-Z0-9]", "").toUpperCase(Locale.ROOT);
		if (prefix.length() > 6) {
			prefix = prefix.substring(0, 6);
		}
		String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
		return "MRN-" + prefix + "-" + suffix;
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
}
