package com.discovery.healthcare.provider.entity;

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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.TenantId;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.UUID;

/**
 * Weekly availability slot for a provider within a tenant.
 */
@Entity
@Table(
	name = "provider_availabilities",
	indexes = {
		@Index(name = "idx_pa_tenant_provider", columnList = "tenant_id,provider_id")
	}
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProviderAvailability {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@TenantId
	@Column(name = "tenant_id", nullable = false, length = 64, updatable = false)
	private String tenantId;

	@Column(name = "provider_id", nullable = false)
	private UUID providerId;

	@Enumerated(EnumType.STRING)
	@Column(name = "day_of_week", nullable = false, length = 15)
	private DayOfWeek dayOfWeek;

	@Column(name = "start_time", nullable = false, length = 5)
	private String startTime;

	@Column(name = "end_time", nullable = false, length = 5)
	private String endTime;

	@Column(name = "slot_duration_minutes", nullable = false)
	@Builder.Default
	private int slotDurationMinutes = 30;

	@Column(name = "telehealth_allowed", nullable = false)
	@Builder.Default
	private boolean telehealthAllowed = true;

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
