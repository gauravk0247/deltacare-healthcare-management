package com.discovery.healthcare.patient.repository;

import com.discovery.healthcare.patient.entity.Gender;
import com.discovery.healthcare.patient.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<Patient, UUID> {

	Optional<Patient> findByIdAndDeletedFalse(UUID id);

	Optional<Patient> findByUsernameIgnoreCaseAndDeletedFalse(String username);

	Optional<Patient> findByMrnIgnoreCaseAndDeletedFalse(String mrn);

	boolean existsByMrnIgnoreCase(String mrn);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

	long countByDeletedFalse();

	long countByActiveTrueAndDeletedFalse();

	@Query("""
		SELECT p FROM Patient p
		WHERE (:includeDeleted = true OR p.deleted = false)
		  AND (:active IS NULL OR p.active = :active)
		  AND (:gender IS NULL OR p.gender = :gender)
		  AND (:primaryProviderId IS NULL OR p.primaryProviderId = :primaryProviderId)
		  AND (:search IS NULL OR LOWER(p.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
		       OR LOWER(p.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
		       OR LOWER(p.email) LIKE LOWER(CONCAT('%', :search, '%'))
		       OR LOWER(p.mrn) LIKE LOWER(CONCAT('%', :search, '%')))
		""")
	Page<Patient> searchPatients(
		@Param("includeDeleted") boolean includeDeleted,
		@Param("active") Boolean active,
		@Param("gender") Gender gender,
		@Param("primaryProviderId") UUID primaryProviderId,
		@Param("search") String search,
		Pageable pageable
	);
}
