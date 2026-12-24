package com.discovery.healthcare.patient.mapper;

import com.discovery.healthcare.patient.dto.response.AppointmentResponse;
import com.discovery.healthcare.patient.dto.response.PatientResponse;
import com.discovery.healthcare.patient.entity.Patient;
import com.discovery.healthcare.patient.entity.PatientAppointment;
import org.springframework.stereotype.Component;

@Component
public class PatientMapper {

	public PatientResponse toDto(Patient p) {
		String fullName = (p.getFirstName() + " " + p.getLastName()).trim();
		return new PatientResponse(
			p.getId(),
			p.getTenantId(),
			p.getAuthUserId(),
			p.getUsername(),
			p.getMrn(),
			p.getFirstName(),
			p.getLastName(),
			fullName,
			p.getDateOfBirth(),
			p.getGender(),
			p.getEmail(),
			p.getPhone(),
			p.getBloodGroup(),
			p.getAddressLine1(),
			p.getAddressLine2(),
			p.getCity(),
			p.getStateCode(),
			p.getPostalCode(),
			p.getCountryCode(),
			p.getEmergencyContactName(),
			p.getEmergencyContactPhone(),
			p.getEmergencyContactRelationship(),
			p.getInsuranceProvider(),
			p.getInsurancePolicyNumber(),
			p.getInsuranceGroupNumber(),
			p.getPrimaryProviderId(),
			p.getAllergies(),
			p.getNotes(),
			p.isActive(),
			p.isDeleted(),
			p.getDeletedAt(),
			p.getCreatedAt(),
			p.getUpdatedAt()
		);
	}

	public AppointmentResponse toAppointmentDto(PatientAppointment a) {
		return new AppointmentResponse(
			a.getId(),
			a.getTenantId(),
			a.getPatientId(),
			a.getProviderId(),
			a.getProviderName(),
			a.getFacilityId(),
			a.getAppointmentType(),
			a.getStatus(),
			a.getScheduledStart(),
			a.getScheduledEnd(),
			a.getReasonForVisit(),
			a.getClinicalNotes(),
			a.getCancellationReason(),
			a.getCreatedAt(),
			a.getUpdatedAt()
		);
	}
}
