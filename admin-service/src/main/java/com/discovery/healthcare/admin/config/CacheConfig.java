package com.discovery.healthcare.admin.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures Spring caching for hot read paths (white-label branding resolution,
 * portal configurations, and dashboard summary).
 * Can be backed by Redis in production without changing service code.
 */
@Configuration
@EnableCaching
public class CacheConfig {

	public static final String CACHE_BRANDING_BY_TENANT_ID = "brandingByTenantId";
	public static final String CACHE_BRANDING_BY_TENANT_CODE = "brandingByTenantCode";
	public static final String CACHE_BRANDING_BY_DOMAIN = "brandingByDomain";
	public static final String CACHE_PORTALS_BY_TENANT_ID = "portalsByTenantId";
	public static final String CACHE_DASHBOARD_SUMMARY = "dashboardSummary";

	@Bean
	public CacheManager cacheManager() {
		return new ConcurrentMapCacheManager(
			CACHE_BRANDING_BY_TENANT_ID,
			CACHE_BRANDING_BY_TENANT_CODE,
			CACHE_BRANDING_BY_DOMAIN,
			CACHE_PORTALS_BY_TENANT_ID,
			CACHE_DASHBOARD_SUMMARY
		);
	}
}
