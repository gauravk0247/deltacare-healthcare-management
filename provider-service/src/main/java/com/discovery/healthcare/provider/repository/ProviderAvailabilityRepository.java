package com.discovery.healthcare.provider.repository;

import com.discovery.healthcare.provider.entity.ProviderAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderAvailabilityRepository extends JpaRepository<ProviderAvailability, UUID> {

	List<ProviderAvailability> findAllByProviderIdOrderByDayOfWeekAscStartTimeAsc(UUID providerId);

	Optional<ProviderAvailability> findByIdAndProviderId(UUID id, UUID providerId);

	void deleteAllByProviderId(UUID providerId);
}
