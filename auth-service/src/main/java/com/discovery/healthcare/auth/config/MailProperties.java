package com.discovery.healthcare.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Outbound email and password-action token settings.
 * Works out of the box with local Mailpit ({@code localhost:1025}) and any free SMTP
 * provider (Brevo, Resend SMTP, Gmail App Password, Mailtrap) via environment variables.
 */
@ConfigurationProperties(prefix = "app.mail")
public record MailProperties(
	boolean enabled,
	boolean failOnError,
	String fromAddress,
	String fromName,
	String defaultPortalBaseUrl,
	boolean useBrandingPortalUrl,
	long inviteTokenTtlHours,
	long resetTokenTtlMinutes
) {
}
