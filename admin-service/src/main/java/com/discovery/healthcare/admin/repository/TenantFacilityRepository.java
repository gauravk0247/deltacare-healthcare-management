package com.discovery.healthcare.admin.repository;

import com.discovery.healthcare.admin.entity.FacilityType;
import com.discovery.healthcare.admin.entity.TenantFacility;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantFacilityRepository extends JpaRepository<TenantFacility, UUID> {

	Optional<TenantFacility> findByIdAndTenantIdAndDeletedFalse(UUID id, UUID tenantId);

	boolean existsByTenantIdAndFacilityCodeIgnoreCase(UUID tenantId, String facilityCode);

	long countByTenantIdAndDeletedFalse(UUID tenantId);

	long countByTenantIdAndActiveTrueAndDeletedFalse(UUID tenantId);

	long countByDeletedFalse();

	long countByActiveTrueAndDeletedFalse();

	@Query("""
		SELECT f.tenantId, COUNT(f) FROM TenantFacility f
		WHERE f.tenantId IN :tenantIds AND f.deleted = false
		GROUP BY f.tenantId
		""")
	List<Object[]> countActiveOrInactiveByTenantIds(@Param("tenantIds") Collection<UUID> tenantIds);

	@Query("""
		SELECT f FROM TenantFacility f
		WHERE f.tenantId = :tenantId
		  AND (:includeDeleted = true OR f.deleted = false)
		  AND (:active IS NULL OR f.active = :active)
		  AND (:facilityType IS NULL OR f.facilityType = :facilityType)
		  AND (
		      :search IS NULL
		      OR LOWER(f.facilityCode) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(f.facilityName) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(f.city) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(f.npiNumber) LIKE LOWER(CONCAT('%', :search, '%'))
		  )
		""")
	Page<TenantFacility> searchFacilities(
		@Param("tenantId") UUID tenantId,
		@Param("includeDeleted") boolean includeDeleted,
		@Param("active") Boolean active,
		@Param("facilityType") FacilityType facilityType,
		@Param("search") String search,
		Pageable pageable
	);
}
