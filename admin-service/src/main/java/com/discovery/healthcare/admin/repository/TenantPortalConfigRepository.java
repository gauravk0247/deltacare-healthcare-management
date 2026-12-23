package com.discovery.healthcare.admin.repository;

import com.discovery.healthcare.admin.entity.PortalType;
import com.discovery.healthcare.admin.entity.TenantPortalConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantPortalConfigRepository extends JpaRepository<TenantPortalConfig, UUID> {

	List<TenantPortalConfig> findAllByTenantIdOrderByPortalTypeAsc(UUID tenantId);

	List<TenantPortalConfig> findAllByTenantIdIn(Collection<UUID> tenantIds);

	Optional<TenantPortalConfig> findByTenantIdAndPortalType(UUID tenantId, PortalType portalType);

	long countByTenantIdAndEnabledTrue(UUID tenantId);

	@Query("SELECT p.portalType, COUNT(p) FROM TenantPortalConfig p WHERE p.enabled = true GROUP BY p.portalType")
	List<Object[]> countEnabledGroupedByPortalType();

	@Query("""
		SELECT p.tenantId, COUNT(p) FROM TenantPortalConfig p
		WHERE p.tenantId IN :tenantIds AND p.enabled = true
		GROUP BY p.tenantId
		""")
	List<Object[]> countEnabledByTenantIds(@Param("tenantIds") Collection<UUID> tenantIds);
}
