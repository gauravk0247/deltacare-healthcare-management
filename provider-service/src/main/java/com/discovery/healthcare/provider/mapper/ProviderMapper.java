package com.discovery.healthcare.provider.mapper;

import com.discovery.healthcare.provider.dto.response.AvailabilitySlotResponse;
import com.discovery.healthcare.provider.dto.response.ProviderResponse;
import com.discovery.healthcare.provider.entity.Provider;
import com.discovery.healthcare.provider.entity.ProviderAvailability;
import org.springframework.stereotype.Component;

@Component
public class ProviderMapper {

	public ProviderResponse toDto(Provider p) {
		String fullName = (p.getFirstName() + " " + p.getLastName()).trim();
		if (p.getCredentials() != null && !p.getCredentials().isBlank()) {
			fullName = fullName + ", " + p.getCredentials().trim();
		}
		return new ProviderResponse(
			p.getId(),
			p.getTenantId(),
			p.getAuthUserId(),
			p.getUsername(),
			p.getProviderCode(),
			p.getNpiNumber(),
			p.getFirstName(),
			p.getLastName(),
			fullName,
			p.getEmail(),
			p.getPhone(),
			p.getProviderType(),
			p.getSpecialty(),
			p.getCredentials(),
			p.getLicenseNumber(),
			p.getLicenseState(),
			p.getFacilityId(),
			p.getDepartment(),
			p.getBio(),
			p.getConsultationFee(),
			p.isAcceptingNewPatients(),
			p.isTelehealthEnabled(),
			p.isActive(),
			p.isDeleted(),
			p.getDeletedAt(),
			p.getCreatedAt(),
			p.getUpdatedAt()
		);
	}

	public AvailabilitySlotResponse toSlotDto(ProviderAvailability slot) {
		return new AvailabilitySlotResponse(
			slot.getId(),
			slot.getTenantId(),
			slot.getProviderId(),
			slot.getDayOfWeek(),
			slot.getStartTime(),
			slot.getEndTime(),
			slot.getSlotDurationMinutes(),
			slot.isTelehealthAllowed(),
			slot.isActive(),
			slot.getCreatedAt(),
			slot.getUpdatedAt()
		);
	}
}
