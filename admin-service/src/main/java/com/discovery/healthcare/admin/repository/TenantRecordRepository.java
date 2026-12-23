package com.discovery.healthcare.admin.repository;

import com.discovery.healthcare.admin.entity.TenantRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantRecordRepository extends JpaRepository<TenantRecord, UUID> {

	List<TenantRecord> findAllByActiveTrueOrderByCreatedAtAsc();

	List<TenantRecord> findAllByOrderByCreatedAtAsc();

	Optional<TenantRecord> findByTenantCodeIgnoreCase(String tenantCode);

	Optional<TenantRecord> findByDomainIgnoreCase(String domain);

	long countByActiveTrueAndTenantCodeNotIgnoreCase(String excludedTenantCode);

	long countByActiveFalseAndTenantCodeNotIgnoreCase(String excludedTenantCode);

	long countByTenantCodeNotIgnoreCase(String excludedTenantCode);

	@Query("""
		SELECT t FROM TenantRecord t
		WHERE (:includePlatform = true OR UPPER(t.tenantCode) <> 'PLATFORM')
		  AND (:active IS NULL OR t.active = :active)
		  AND (:tenantCode IS NULL OR LOWER(t.tenantCode) = LOWER(:tenantCode))
		  AND (
		      :search IS NULL
		      OR LOWER(t.tenantCode) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(t.organizationName) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(t.domain) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(t.contactEmail) LIKE LOWER(CONCAT('%', :search, '%'))
		  )
		""")
	Page<TenantRecord> searchTenants(
		@Param("includePlatform") boolean includePlatform,
		@Param("active") Boolean active,
		@Param("tenantCode") String tenantCode,
		@Param("search") String search,
		Pageable pageable
	);
}
