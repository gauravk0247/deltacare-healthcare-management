package com.discovery.healthcare.admin.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Portal-specific configuration and EHR feature toggles for a tenant's
 * {@code ADMIN}, {@code PROVIDER}, and {@code PATIENT} portals.
 */
@Entity
@Table(
	name = "tenant_portal_configs",
	uniqueConstraints = @UniqueConstraint(name = "uk_tpc_tenant_portal", columnNames = {"tenant_id", "portal_type"}),
	indexes = {
		@Index(name = "idx_tpc_tenant_id", columnList = "tenant_id"),
		@Index(name = "idx_tpc_tenant_code", columnList = "tenant_code"),
		@Index(name = "idx_tpc_portal_type", columnList = "portal_type"),
		@Index(name = "idx_tpc_enabled", columnList = "enabled")
	}
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantPortalConfig {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "tenant_id", nullable = false)
	private UUID tenantId;

	@Column(name = "tenant_code", nullable = false, length = 64)
	private String tenantCode;

	@Enumerated(EnumType.STRING)
	@Column(name = "portal_type", nullable = false, length = 20)
	private PortalType portalType;

	@Column(nullable = false)
	@Builder.Default
	private boolean enabled = true;

	@Column(name = "portal_title", length = 150)
	private String portalTitle;

	@Column(name = "subdomain", length = 100)
	private String subdomain;

	@Column(name = "portal_url", length = 300)
	private String portalUrl;

	@Column(name = "allow_self_registration", nullable = false)
	@Builder.Default
	private boolean allowSelfRegistration = false;

	@Column(name = "mfa_required", nullable = false)
	@Builder.Default
	private boolean mfaRequired = false;

	@Column(name = "sso_enabled", nullable = false)
	@Builder.Default
	private boolean ssoEnabled = false;

	@Column(name = "session_timeout_minutes", nullable = false)
	@Builder.Default
	private int sessionTimeoutMinutes = 30;

	@Column(name = "enabled_modules", length = 1000)
	private String enabledModules;

	@Column(name = "custom_css_url", length = 500)
	private String customCssUrl;

	@Column(name = "welcome_message", length = 500)
	private String welcomeMessage;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}
}
