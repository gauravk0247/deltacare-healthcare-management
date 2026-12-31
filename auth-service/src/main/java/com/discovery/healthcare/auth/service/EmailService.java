package com.discovery.healthcare.auth.service;

import com.discovery.healthcare.auth.entity.PortalType;
import com.discovery.healthcare.auth.entity.Role;

/**
 * Sends transactional EHR account emails (invitations / set-password links,
 * password resets, and security confirmations).
 */
public interface EmailService {

	/**
	 * Sends an onboarding invitation email allowing a newly created Admin, Provider,
	 * Patient, or Staff user to set their password for the first time.
	 *
	 * @return {@code true} if the email was accepted by the SMTP server, {@code false} if skipped or failed gracefully
	 */
	boolean sendSetPasswordInvite(
		String recipientEmail,
		String fullName,
		String username,
		String organizationName,
		String tenantCode,
		Role role,
		PortalType portalType,
		String setPasswordUrl,
		long expiresInHours
	);

	/**
	 * Sends a forgot-password reset email with a single-use link.
	 *
	 * @return {@code true} if the email was accepted by the SMTP server, {@code false} if skipped or failed gracefully
	 */
	boolean sendPasswordResetEmail(
		String recipientEmail,
		String fullName,
		String organizationName,
		PortalType portalType,
		String resetPasswordUrl,
		long expiresInMinutes
	);

	/**
	 * Sends a security confirmation email after a user sets or resets their password.
	 *
	 * @return {@code true} if the email was accepted by the SMTP server, {@code false} if skipped or failed gracefully
	 */
	boolean sendPasswordChangedEmail(
		String recipientEmail,
		String fullName,
		String organizationName,
		PortalType portalType,
		String loginUrl
	);
}
