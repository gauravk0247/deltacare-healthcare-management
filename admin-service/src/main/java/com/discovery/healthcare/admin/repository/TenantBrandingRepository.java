package com.discovery.healthcare.admin.repository;

import com.discovery.healthcare.admin.entity.TenantBranding;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantBrandingRepository extends JpaRepository<TenantBranding, UUID> {

	Optional<TenantBranding> findByTenantId(UUID tenantId);

	Optional<TenantBranding> findByTenantCodeIgnoreCase(String tenantCode);

	Optional<TenantBranding> findByCustomDomainIgnoreCase(String customDomain);

	boolean existsByCustomDomainIgnoreCaseAndTenantIdNot(String customDomain, UUID tenantId);

	List<TenantBranding> findAllByTenantIdIn(Collection<UUID> tenantIds);

	long countByActiveTrue();

	@Query("""
		SELECT b FROM TenantBranding b
		WHERE (:active IS NULL OR b.active = :active)
		  AND (:tenantCode IS NULL OR LOWER(b.tenantCode) = LOWER(:tenantCode))
		  AND (
		      :search IS NULL
		      OR LOWER(b.tenantCode) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(b.companyDisplayName) LIKE LOWER(CONCAT('%', :search, '%'))
		      OR LOWER(b.customDomain) LIKE LOWER(CONCAT('%', :search, '%'))
		  )
		""")
	Page<TenantBranding> searchBrandings(
		@Param("active") Boolean active,
		@Param("tenantCode") String tenantCode,
		@Param("search") String search,
		Pageable pageable
	);
}
