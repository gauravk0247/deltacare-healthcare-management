package com.discovery.healthcare.auth.service.impl;

import com.discovery.healthcare.auth.config.MailProperties;
import com.discovery.healthcare.auth.entity.PortalType;
import com.discovery.healthcare.auth.entity.Role;
import com.discovery.healthcare.auth.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

/**
 * SMTP-backed {@link EmailService} compatible with Mailpit (free local inbox UI)
 * and any free SMTP relay (Brevo, Resend SMTP, Gmail App Password, Mailtrap).
 * Never logs raw invite or reset tokens.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

	private final ObjectProvider<JavaMailSender> mailSenderProvider;
	private final MailProperties mailProperties;

	@Override
	public boolean sendSetPasswordInvite(
		String recipientEmail,
		String fullName,
		String username,
		String organizationName,
		String tenantCode,
		Role role,
		PortalType portalType,
		String setPasswordUrl,
		long expiresInHours
	) {
		String orgDisplay = safeText(organizationName, "DeltaCare Healthcare");
		String portalDisplay = portalLabel(portalType);
		String roleDisplay = role != null ? role.getDisplayName() : "User";
		String subject = "Welcome to " + orgDisplay + " — Set your " + portalDisplay + " password";

		String plainText = """
			Hello %s,

			Your %s account has been created for %s (%s).

			Role: %s
			Username: %s
			Organization Code: %s

			Please set your password using the secure link below (valid for %d hours):
			%s

			If you did not expect this invitation, please ignore this email or contact your clinic administrator.

			Thank you,
			%s
			""".formatted(
			safeText(fullName, username),
			portalDisplay,
			orgDisplay,
			portalDisplay,
			roleDisplay,
			username,
			tenantCode,
			expiresInHours,
			setPasswordUrl,
			orgDisplay
		);

		String html = wrapHtml(
			orgDisplay,
			"Welcome to " + escapeHtml(portalDisplay),
			"""
				<p>Hello <strong>%s</strong>,</p>
				<p>Your account has been created for <strong>%s</strong> (%s).</p>
				<div style="background:#f8fafc;border:1px solid #e2e8f0;border-radius:8px;padding:14px 16px;margin:16px 0;font-size:14px;line-height:1.6;">
				  <div><strong>Role:</strong> %s</div>
				  <div><strong>Username:</strong> <code>%s</code></div>
				  <div><strong>Organization Code:</strong> <code>%s</code></div>
				</div>
				<p>Click the button below to choose your password and activate access to your portal:</p>
				<p style="margin:24px 0;">
				  <a href="%s" style="background:#0f766e;color:#ffffff;text-decoration:none;padding:12px 22px;border-radius:6px;font-weight:600;display:inline-block;">Set Your Password</a>
				</p>
				<p style="font-size:13px;color:#475569;">This single-use link expires in <strong>%d hours</strong>. If the button doesn't work, copy and paste this URL into your browser:</p>
				<p style="font-size:12px;color:#64748b;word-break:break-all;">%s</p>
				<p style="font-size:12px;color:#64748b;margin-top:24px;">If you did not expect this invitation, you can safely ignore this email.</p>
				""".formatted(
				escapeHtml(safeText(fullName, username)),
				escapeHtml(orgDisplay),
				escapeHtml(portalDisplay),
				escapeHtml(roleDisplay),
				escapeHtml(username),
				escapeHtml(tenantCode),
				escapeHtml(setPasswordUrl),
				expiresInHours,
				escapeHtml(setPasswordUrl)
			)
		);

		return sendEmail(recipientEmail, subject, plainText, html, "set-password invite");
	}

	@Override
	public boolean sendPasswordResetEmail(
		String recipientEmail,
		String fullName,
		String organizationName,
		PortalType portalType,
		String resetPasswordUrl,
		long expiresInMinutes
	) {
		String orgDisplay = safeText(organizationName, "DeltaCare Healthcare");
		String portalDisplay = portalLabel(portalType);
		String subject = "Reset your " + orgDisplay + " " + portalDisplay + " password";

		String plainText = """
			Hello %s,

			We received a request to reset the password for your %s account at %s.

			Use the secure link below to choose a new password (valid for %d minutes):
			%s

			If you did not request a password reset, you can safely ignore this email. Your password will remain unchanged.

			Thank you,
			%s
			""".formatted(
			safeText(fullName, "User"),
			portalDisplay,
			orgDisplay,
			expiresInMinutes,
			resetPasswordUrl,
			orgDisplay
		);

		String html = wrapHtml(
			orgDisplay,
			"Password Reset Request",
			"""
				<p>Hello <strong>%s</strong>,</p>
				<p>We received a request to reset the password for your <strong>%s</strong> account at <strong>%s</strong>.</p>
				<p style="margin:24px 0;">
				  <a href="%s" style="background:#0f766e;color:#ffffff;text-decoration:none;padding:12px 22px;border-radius:6px;font-weight:600;display:inline-block;">Reset Password</a>
				</p>
				<p style="font-size:13px;color:#475569;">This single-use link expires in <strong>%d minutes</strong>. If the button doesn't work, copy and paste this URL into your browser:</p>
				<p style="font-size:12px;color:#64748b;word-break:break-all;">%s</p>
				<p style="font-size:12px;color:#64748b;margin-top:24px;">If you did not request a password reset, please ignore this email. Your password will remain unchanged.</p>
				""".formatted(
				escapeHtml(safeText(fullName, "User")),
				escapeHtml(portalDisplay),
				escapeHtml(orgDisplay),
				escapeHtml(resetPasswordUrl),
				expiresInMinutes,
				escapeHtml(resetPasswordUrl)
			)
		);

		return sendEmail(recipientEmail, subject, plainText, html, "password reset");
	}

	@Override
	public boolean sendPasswordChangedEmail(
		String recipientEmail,
		String fullName,
		String organizationName,
		PortalType portalType,
		String loginUrl
	) {
		String orgDisplay = safeText(organizationName, "DeltaCare Healthcare");
		String portalDisplay = portalLabel(portalType);
		String subject = "Your " + orgDisplay + " password has been updated";

		String plainText = """
			Hello %s,

			Your password for the %s at %s was successfully updated.

			You can sign in here:
			%s

			If you did not make this change, please contact your administrator immediately.

			Thank you,
			%s
			""".formatted(
			safeText(fullName, "User"),
			portalDisplay,
			orgDisplay,
			loginUrl,
			orgDisplay
		);

		String html = wrapHtml(
			orgDisplay,
			"Password Updated",
			"""
				<p>Hello <strong>%s</strong>,</p>
				<p>Your password for the <strong>%s</strong> at <strong>%s</strong> was successfully updated.</p>
				<p style="margin:24px 0;">
				  <a href="%s" style="background:#0f766e;color:#ffffff;text-decoration:none;padding:12px 22px;border-radius:6px;font-weight:600;display:inline-block;">Sign In to Portal</a>
				</p>
				<p style="font-size:12px;color:#64748b;margin-top:24px;">If you did not make this change, please contact your administrator immediately.</p>
				""".formatted(
				escapeHtml(safeText(fullName, "User")),
				escapeHtml(portalDisplay),
				escapeHtml(orgDisplay),
				escapeHtml(loginUrl)
			)
		);

		return sendEmail(recipientEmail, subject, plainText, html, "password changed confirmation");
	}

	private boolean sendEmail(String to, String subject, String plainText, String html, String emailKind) {
		if (!mailProperties.enabled()) {
			log.info("Email sending disabled (app.mail.enabled=false); skipped {} email to '{}'", emailKind, to);
			return false;
		}
		JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
		if (mailSender == null) {
			String msg = "JavaMailSender bean is unavailable; cannot send " + emailKind + " email to '" + to + "'";
			if (mailProperties.failOnError()) {
				throw new IllegalStateException(msg);
			}
			log.warn(msg);
			return false;
		}

		try {
			MimeMessage message = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
			helper.setFrom(mailProperties.fromAddress(), mailProperties.fromName());
			helper.setTo(to);
			helper.setSubject(subject);
			helper.setText(plainText, html);
			mailSender.send(message);
			log.info("Sent {} email to '{}'", emailKind, to);
			return true;
		} catch (MailException | MessagingException | UnsupportedEncodingException ex) {
			if (mailProperties.failOnError()) {
				throw new IllegalStateException("Failed to send " + emailKind + " email: " + ex.getMessage(), ex);
			}
			log.warn("Failed to send {} email to '{}' (continuing because failOnError=false): {}", emailKind, to, ex.getMessage());
			return false;
		}
	}

	private String portalLabel(PortalType portalType) {
		if (portalType == null) {
			return "DeltaCare Portal";
		}
		return switch (portalType) {
			case ADMIN -> "Admin Portal";
			case PROVIDER -> "Provider Portal";
			case PATIENT -> "Patient Portal";
		};
	}

	private String wrapHtml(String organizationName, String heading, String bodyContent) {
		return """
			<!DOCTYPE html>
			<html lang="en">
			<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0"></head>
			<body style="margin:0;padding:24px;background:#f1f5f9;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#1e293b;">
			  <div style="max-width:560px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid #e2e8f0;">
			    <div style="background:#0f766e;color:#ffffff;padding:20px 28px;">
			      <div style="font-size:12px;text-transform:uppercase;letter-spacing:0.08em;opacity:0.9;">%s</div>
			      <h1 style="margin:6px 0 0;font-size:20px;font-weight:600;">%s</h1>
			    </div>
			    <div style="padding:28px;font-size:15px;line-height:1.6;">
			      %s
			    </div>
			    <div style="background:#f8fafc;border-top:1px solid #e2e8f0;padding:14px 28px;font-size:12px;color:#64748b;">
			      Sent securely by %s EHR Platform. Please do not reply directly to this automated message.
			    </div>
			  </div>
			</body>
			</html>
			""".formatted(escapeHtml(organizationName), heading, bodyContent, escapeHtml(organizationName));
	}

	private String safeText(String value, String fallback) {
		return (value != null && !value.isBlank()) ? value.trim() : fallback;
	}

	private String escapeHtml(String value) {
		if (value == null) {
			return "";
		}
		return value
			.replace("&", "&amp;")
			.replace("<", "&lt;")
			.replace(">", "&gt;")
			.replace("\"", "&quot;")
			.replace("'", "&#39;");
	}
}
