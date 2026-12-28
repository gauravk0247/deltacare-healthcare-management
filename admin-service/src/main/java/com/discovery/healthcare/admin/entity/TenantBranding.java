package com.discovery.healthcare.admin.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * White-label company branding and portal theme configuration for a hospital/provider tenant.
 */
@Entity
@Table(
	name = "tenant_branding",
	indexes = {
		@Index(name = "idx_tb_tenant_code", columnList = "tenant_code"),
		@Index(name = "idx_tb_custom_domain", columnList = "custom_domain"),
		@Index(name = "idx_tb_active", columnList = "active")
	}
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantBranding {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "tenant_id", nullable = false, unique = true)
	private UUID tenantId;

	@Column(name = "tenant_code", nullable = false, unique = true, length = 64)
	private String tenantCode;

	@Column(name = "company_display_name", nullable = false, length = 200)
	private String companyDisplayName;

	@Column(name = "legal_name", length = 250)
	private String legalName;

	@Column(name = "tagline", length = 255)
	private String tagline;

	@Column(name = "logo_url", length = 500)
	private String logoUrl;

	@Column(name = "dark_logo_url", length = 500)
	private String darkLogoUrl;

	@Column(name = "favicon_url", length = 500)
	private String faviconUrl;

	@Column(name = "primary_color", length = 20)
	private String primaryColor;

	@Column(name = "secondary_color", length = 20)
	private String secondaryColor;

	@Column(name = "accent_color", length = 20)
	private String accentColor;

	@Column(name = "theme_preset", length = 40)
	private String themePreset;

	@Column(name = "color_palette_json", length = 16000)
	private String colorPaletteJson;

	@Column(name = "custom_domain", unique = true, length = 150)
	private String customDomain;

	@Column(name = "admin_portal_url", length = 300)
	private String adminPortalUrl;

	@Column(name = "provider_portal_url", length = 300)
	private String providerPortalUrl;

	@Column(name = "patient_portal_url", length = 300)
	private String patientPortalUrl;

	@Column(name = "support_email", length = 150)
	private String supportEmail;

	@Column(name = "support_phone", length = 32)
	private String supportPhone;

	@Column(name = "website_url", length = 300)
	private String websiteUrl;

	@Column(name = "footer_text", length = 500)
	private String footerText;

	@Column(name = "default_timezone", nullable = false, length = 64)
	@Builder.Default
	private String defaultTimezone = "UTC";

	@Column(name = "default_locale", nullable = false, length = 20)
	@Builder.Default
	private String defaultLocale = "en-US";

	@Column(nullable = false)
	@Builder.Default
	private boolean active = true;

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
