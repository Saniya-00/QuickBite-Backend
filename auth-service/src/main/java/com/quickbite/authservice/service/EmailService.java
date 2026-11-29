package com.quickbite.authservice.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.quickbite.authservice.entity.RestaurantApplication;

@Service
public class EmailService {

	private static final Logger log = LoggerFactory.getLogger(EmailService.class);
	private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC);

	private final JavaMailSender mailSender;
	private final String adminEmail1;
	private final String adminEmail2;
	private final String adminEmail3;
	private final String mailUsername;
	private final String mailPassword;
	private final String mailFrom;
	private final String frontendUrl;

	public EmailService(
			JavaMailSender mailSender,
			@Value("${quickbite.admin.email1:}") String adminEmail1,
			@Value("${quickbite.admin.email2:}") String adminEmail2,
			@Value("${quickbite.admin.email3:}") String adminEmail3,
			@Value("${spring.mail.username:}") String mailUsername,
			@Value("${spring.mail.password:}") String mailPassword,
			@Value("${quickbite.mail.from:}") String mailFrom,
			@Value("${quickbite.frontend-url:http://localhost:5173}") String frontendUrl) {
		this.mailSender = mailSender;
		this.adminEmail1 = adminEmail1;
		this.adminEmail2 = adminEmail2;
		this.adminEmail3 = adminEmail3;
		this.mailUsername = mailUsername;
		this.mailPassword = mailPassword;
		this.mailFrom = mailFrom;
		this.frontendUrl = frontendUrl;
	}

	public List<String> getConfiguredAdminEmails() {
		Set<String> recipients = new LinkedHashSet<>();
		addIfPresent(recipients, adminEmail1);
		addIfPresent(recipients, adminEmail2);
		addIfPresent(recipients, adminEmail3);
		return new ArrayList<>(recipients);
	}

	public String sendAdminNewApplicationNotifications(RestaurantApplication app) {
		List<String> recipients = getConfiguredAdminEmails();
		if (recipients.isEmpty()) {
			return "FAILED: No administrator email recipients configured";
		}
		if (!hasSmtpCredentials()) {
			String status = "NOT_SENT: SMTP credentials (MAIL_USERNAME / MAIL_PASSWORD) not configured for ["
					+ String.join(", ", recipients) + "]";
			log.warn("Admin email not sent for {}: {}", app.getApplicationCode(), status);
			return status;
		}

		String reviewUrl = trimTrailingSlash(frontendUrl) + "/admin/applications/" + app.getApplicationId();
		String body = String.format(
				"A %srestaurant partner application has been submitted on QuickBite and requires your review.%n%n"
						+ "Application ID: %s%n"
						+ "Restaurant Name: %s%n"
						+ "Owner Name: %s%n"
						+ "Registered Email: %s%n"
						+ "Contact Number: %s%n"
						+ "City / Cuisine: %s | %s%n"
						+ "Submission Timestamp (UTC): %s%n%n"
						+ "Review Application (Admin Login Required):%n%s%n",
				Boolean.TRUE.equals(app.getResubmitted()) ? "resubmitted " : "",
				app.getApplicationCode(),
				app.getRestaurantName(),
				app.getOwnerFullName(),
				app.getEmail(),
				app.getPhone(),
				app.getCity(),
				app.getCuisineType(),
				TS_FORMAT.format(app.getUpdatedAt()),
				reviewUrl);

		return sendEmail(
				recipients.toArray(new String[0]),
				"New Restaurant Registration — QuickBite Approval Required",
				body);
	}

	public String sendApprovalActivationEmail(RestaurantApplication app, String rawToken) {
		if (!hasSmtpCredentials()) {
			String status = "NOT_SENT: SMTP credentials (MAIL_USERNAME / MAIL_PASSWORD) not configured for ["
					+ app.getEmail() + "]";
			log.warn("Approval activation email not sent for {}: {}", app.getApplicationCode(), status);
			return status;
		}

		String encodedToken = URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
		String activationUrl = trimTrailingSlash(frontendUrl) + "/activate-restaurant?token=" + encodedToken;
		String body = String.format(
				"Hello %s,%n%n"
						+ "Congratulations! Your restaurant partner application (%s) for \"%s\" has been approved by the QuickBite Admin team.%n%n"
						+ "To complete onboarding and activate your RESTAURANT account, open the single-use activation link below, confirm your registered email (%s), and set your own password:%n%n"
						+ "%s%n%n"
						+ "This activation link expires at %s (UTC) and becomes unusable once your account is activated.%n"
						+ "If you did not request this application, please ignore this message.%n",
				app.getOwnerFullName(),
				app.getApplicationCode(),
				app.getRestaurantName(),
				app.getEmail(),
				activationUrl,
				TS_FORMAT.format(app.getActivationTokenExpiresAt()));

		return sendEmail(
				new String[] { app.getEmail() },
				"QuickBite Restaurant Approved — Activate Your Account",
				body);
	}

	public String sendRejectionEmail(RestaurantApplication app) {
		if (!hasSmtpCredentials()) {
			String status = "NOT_SENT: SMTP credentials (MAIL_USERNAME / MAIL_PASSWORD) not configured for ["
					+ app.getEmail() + "]";
			log.warn("Rejection email not sent for {}: {}", app.getApplicationCode(), status);
			return status;
		}

		String reapplyUrl = trimTrailingSlash(frontendUrl) + "/restaurant/apply";
		String body = String.format(
				"Hello %s,%n%n"
						+ "We have reviewed your QuickBite restaurant partner application (%s) for \"%s\".%n"
						+ "Unfortunately, the application was rejected for the following reason:%n%n"
						+ "%s%n%n"
						+ "You may update your supporting details or documents and resubmit your application at:%n%s%n",
				app.getOwnerFullName(),
				app.getApplicationCode(),
				app.getRestaurantName(),
				app.getRejectionReason(),
				reapplyUrl);

		return sendEmail(
				new String[] { app.getEmail() },
				"QuickBite Restaurant Application Update — Action Required",
				body);
	}

	public String sendPartnershipRemovedEmail(
			String toEmail,
			String restaurantName,
			String ownerName,
			String applicationCode,
			String reason) {
		if (!isNonBlank(toEmail)) {
			return "NOT_SENT: No restaurant email address on file";
		}
		if (!hasSmtpCredentials()) {
			String status = "NOT_SENT: SMTP credentials (MAIL_USERNAME / MAIL_PASSWORD) not configured for ["
					+ toEmail + "]";
			log.warn("Partnership removal email not sent to {}: {}", toEmail, status);
			return status;
		}

		String greetingName = isNonBlank(ownerName) ? ownerName.trim() : "Restaurant Partner";
		String ref = isNonBlank(applicationCode) ? " (" + applicationCode + ")" : "";
		String body = String.format(
				"Hello %s,%n%n"
						+ "This notice is to inform you that your restaurant \"%s\"%s has been removed from QuickBite and your restaurant partner account has been deactivated by the QuickBite Admin team.%n%n"
						+ "Reason for Removal:%n%s%n%n"
						+ "Your menu and restaurant profile are no longer active on the platform, and sign-in access has been disabled.%n"
						+ "If you believe this action was taken in error or wish to appeal, please contact QuickBite Partner Support.%n",
				greetingName,
				isNonBlank(restaurantName) ? restaurantName : "your restaurant",
				ref,
				reason);

		return sendEmail(
				new String[] { toEmail.trim().toLowerCase() },
				"QuickBite Partnership Notice — Your Restaurant Has Been Removed",
				body);
	}

	private String sendEmail(String[] to, String subject, String body) {
		try {
			SimpleMailMessage message = new SimpleMailMessage();
			boolean useCustomFrom = isNonBlank(mailFrom) && !"noreply@quickbite.local".equalsIgnoreCase(mailFrom.trim());
			String sender = useCustomFrom ? mailFrom.trim() : mailUsername.trim();
			message.setFrom(sender);
			message.setTo(to);
			message.setSubject(subject);
			message.setText(body);
			mailSender.send(message);
			return "SENT to " + String.join(", ", to);
		} catch (MailException ex) {
			log.error("SMTP delivery failed to {}: {}", String.join(", ", to), ex.getMessage());
			return "FAILED: " + ex.getMessage();
		}
	}

	private boolean hasSmtpCredentials() {
		return isNonBlank(mailUsername) && isNonBlank(mailPassword);
	}

	private static void addIfPresent(Set<String> set, String value) {
		if (isNonBlank(value)) {
			set.add(value.trim().toLowerCase());
		}
	}

	private static boolean isNonBlank(String value) {
		return value != null && !value.trim().isEmpty();
	}

	private static String trimTrailingSlash(String value) {
		if (value == null) {
			return "";
		}
		return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
	}
}

