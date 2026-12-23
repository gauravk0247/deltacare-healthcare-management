package com.discovery.healthcare.admin.mapper;

import com.discovery.healthcare.admin.dto.request.CreateFacilityRequest;
import com.discovery.healthcare.admin.dto.request.UpdateFacilityRequest;
import com.discovery.healthcare.admin.dto.response.FacilityResponse;
import com.discovery.healthcare.admin.entity.TenantFacility;
import com.discovery.healthcare.admin.entity.TenantRecord;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Standard mapper translating between {@link TenantFacility} entities and facility DTOs.
 */
@Component
public class TenantFacilityMapper {

	public TenantFacility toEntity(CreateFacilityRequest request, TenantRecord tenant) {
		return TenantFacility.builder()
			.tenantId(tenant.getId())
			.tenantCode(tenant.getTenantCode())
			.facilityCode(request.facilityCode().trim().toUpperCase(Locale.ROOT))
			.facilityName(request.facilityName().trim())
			.facilityType(request.facilityType())
			.npiNumber(trimOrNull(request.npiNumber()))
			.phone(trimOrNull(request.phone()))
			.email(normalizeEmail(request.email()))
			.addressLine1(trimOrNull(request.addressLine1()))
			.addressLine2(trimOrNull(request.addressLine2()))
			.city(trimOrNull(request.city()))
			.stateCode(normalizeUpperOrNull(request.stateCode()))
			.postalCode(trimOrNull(request.postalCode()))
			.countryCode(request.countryCode() != null && !request.countryCode().isBlank()
				? request.countryCode().trim().toUpperCase(Locale.ROOT)
				: "US")
			.timezone(request.timezone() != null && !request.timezone().isBlank()
				? request.timezone().trim()
				: "America/New_York")
			.active(true)
			.deleted(false)
			.build();
	}

	public void updateEntity(TenantFacility entity, UpdateFacilityRequest request) {
		entity.setFacilityName(request.facilityName().trim());
		entity.setFacilityType(request.facilityType());
		entity.setNpiNumber(trimOrNull(request.npiNumber()));
		entity.setPhone(trimOrNull(request.phone()));
		entity.setEmail(normalizeEmail(request.email()));
		entity.setAddressLine1(trimOrNull(request.addressLine1()));
		entity.setAddressLine2(trimOrNull(request.addressLine2()));
		entity.setCity(trimOrNull(request.city()));
		entity.setStateCode(normalizeUpperOrNull(request.stateCode()));
		entity.setPostalCode(trimOrNull(request.postalCode()));
		if (request.countryCode() != null && !request.countryCode().isBlank()) {
			entity.setCountryCode(request.countryCode().trim().toUpperCase(Locale.ROOT));
		}
		if (request.timezone() != null && !request.timezone().isBlank()) {
			entity.setTimezone(request.timezone().trim());
		}
		if (request.active() != null) {
			entity.setActive(request.active());
		}
	}

	public FacilityResponse toDto(TenantFacility entity) {
		return new FacilityResponse(
			entity.getId(),
			entity.getTenantId(),
			entity.getTenantCode(),
			entity.getFacilityCode(),
			entity.getFacilityName(),
			entity.getFacilityType(),
			entity.getNpiNumber(),
			entity.getPhone(),
			entity.getEmail(),
			entity.getAddressLine1(),
			entity.getAddressLine2(),
			entity.getCity(),
			entity.getStateCode(),
			entity.getPostalCode(),
			entity.getCountryCode(),
			entity.getTimezone(),
			entity.isActive(),
			entity.isDeleted(),
			entity.getDeletedAt(),
			entity.getCreatedAt(),
			entity.getUpdatedAt()
		);
	}

	private String trimOrNull(String value) {
		return (value == null || value.isBlank()) ? null : value.trim();
	}

	private String normalizeUpperOrNull(String value) {
		String trimmed = trimOrNull(value);
		return trimmed == null ? null : trimmed.toUpperCase(Locale.ROOT);
	}

	private String normalizeEmail(String value) {
		String trimmed = trimOrNull(value);
		return trimmed == null ? null : trimmed.toLowerCase(Locale.ROOT);
	}
}
