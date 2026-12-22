package com.discovery.healthcare.auth.repository;

import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Tenant-isolated repository for managing {@link UserAccount} persistence in PostgreSQL.
 */
public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

	Optional<UserAccount> findByUsernameIgnoreCase(String username);

	Optional<UserAccount> findByUsernameIgnoreCaseAndDeletedFalse(String username);

	Optional<UserAccount> findByEmailIgnoreCase(String email);

	Optional<UserAccount> findByUsernameIgnoreCaseOrEmailIgnoreCase(String username, String email);

	@Query("""
		SELECT u FROM UserAccount u
		WHERE (LOWER(u.username) = LOWER(:username) OR LOWER(u.email) = LOWER(:email))
		  AND u.deleted = false
		""")
	Optional<UserAccount> findActiveByUsernameOrEmail(
		@Param("username") String username,
		@Param("email") String email
	);

	Optional<UserAccount> findByIdAndDeletedFalse(UUID id);

	boolean existsByUsernameIgnoreCase(String username);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

	boolean existsByRole(Role role);

	Optional<UserAccount> findFirstByRole(Role role);

	Optional<UserAccount> findByIdAndRoleIn(UUID id, Collection<Role> roles);

	Optional<UserAccount> findByIdAndRoleInAndDeletedFalse(UUID id, Collection<Role> roles);

	List<UserAccount> findAllByOrderByCreatedAtDesc();

	List<UserAccount> findAllByDeletedFalseOrderByCreatedAtDesc();

	List<UserAccount> findAllByRoleInOrderByCreatedAtDesc(Collection<Role> roles);
}
