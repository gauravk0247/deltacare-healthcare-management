package com.discovery.healthcare.provider.repository;

import com.discovery.healthcare.provider.entity.Provider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderRepository extends JpaRepository<Provider, UUID> {

	Optional<Provider> findByIdAndDeletedFalse(UUID id);

	Optional<Provider> findByUsernameIgnoreCaseAndDeletedFalse(String username);

	Optional<Provider> findByProviderCodeIgnoreCaseAndDeletedFalse(String providerCode);

	boolean existsByProviderCodeIgnoreCase(String providerCode);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

	long countByDeletedFalse();

	long countByActiveTrueAndDeletedFalse();

	long countByAcceptingNewPatientsTrueAndActiveTrueAndDeletedFalse();

	long countByTelehealthEnabledTrueAndActiveTrueAndDeletedFalse();

	List<Provider> findAllByDeletedFalse();

	@Query("""
		SELECT p FROM Provider p
		WHERE (:includeDeleted = true OR p.deleted = false)
		  AND (:active IS NULL OR p.active = :active)
		  AND (:accepting IS NULL OR p.acceptingNewPatients = :accepting)
		  AND (:facilityId IS NULL OR p.facilityId = :facilityId)
		  AND (:specialty IS NULL OR LOWER(p.specialty) = LOWER(:specialty))
		  AND (:search IS NULL OR LOWER(p.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
		       OR LOWER(p.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
		       OR LOWER(p.email) LIKE LOWER(CONCAT('%', :search, '%'))
		       OR LOWER(p.providerCode) LIKE LOWER(CONCAT('%', :search, '%'))
		       OR LOWER(p.specialty) LIKE LOWER(CONCAT('%', :search, '%')))
		""")
	Page<Provider> searchProviders(
		@Param("includeDeleted") boolean includeDeleted,
		@Param("active") Boolean active,
		@Param("accepting") Boolean accepting,
		@Param("facilityId") UUID facilityId,
		@Param("specialty") String specialty,
		@Param("search") String search,
		Pageable pageable
	);
}
