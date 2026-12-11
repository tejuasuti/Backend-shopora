package com.shopora.service;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final RestClient brevoClient;

    @Value("${BREVO_API_KEY:}")
    private String brevoApiKey;

    @Value("${BREVO_SENDER_EMAIL:}")
    private String brevoSenderEmail;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${app.mail.from:no-reply@shopora.com}")
    private String fromAddress;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5_000);
        requestFactory.setReadTimeout(10_000);
        this.brevoClient = RestClient.builder()
                .baseUrl("https://api.brevo.com")
                .requestFactory(requestFactory)
                .build();
    }

    public void ensureSmtpConfigured() {
        if (mailUsername == null || mailUsername.isBlank() || mailPassword == null || mailPassword.isBlank()) {
            log.error("Gmail SMTP email delivery failed: MAIL_USERNAME or MAIL_PASSWORD environment variable is not configured.");
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery is not configured on the server. Please set MAIL_USERNAME and MAIL_PASSWORD (Gmail App Password) in environment variables or C:\\Project\\backend\\.env."
            );
        }
    }

    /**
     * Sends the 6-digit OTP by email.
     * Never logs OTP values, passwords, or secrets.
     */
    public void sendOtpEmail(String toEmail, String otpCode, String userName) {
        String subject = "SHOPORA \u2013 Password Reset Verification Code";
        String plainText =
                "Hello,\n\n"
                + "We received a request to reset your SHOPORA account password.\n\n"
                + "Your verification code is: " + otpCode + "\n\n"
                + "This OTP is valid for five minutes.\n\n"
                + "If you did not request this password reset, please ignore this email.\n\n"
                + "Thank you,\n"
                + "SHOPORA Team.";

        String htmlBody =
                "<div style=\"font-family:'Manrope',Arial,sans-serif;max-width:540px;margin:0 auto;background:#f8f7f3;padding:32px;border:1px solid #dfe3df;border-radius:6px;\">"
                + "<div style=\"font-weight:800;letter-spacing:0.19em;color:#244b3c;font-size:15px;margin-bottom:22px;\">SHOPORA</div>"
                + "<p style=\"color:#252525;font-size:14px;margin:0 0 12px;\">Hello,</p>"
                + "<p style=\"color:#4b554f;font-size:14px;line-height:1.6;margin:0 0 18px;\">We received a request to reset your SHOPORA account password.</p>"
                + "<p style=\"color:#252525;font-size:13px;font-weight:600;margin:0 0 8px;\">Your verification code is:</p>"
                + "<div style=\"background:#244b3c;color:#ffffff;font-family:'DM Mono',monospace;font-size:30px;font-weight:700;letter-spacing:0.28em;text-align:center;padding:18px;margin:12px 0 20px;border-radius:4px;\">"
                + otpCode
                + "</div>"
                + "<p style=\"color:#4b554f;font-size:13px;line-height:1.6;margin:0 0 10px;\">This OTP is valid for <strong>five minutes</strong>.</p>"
                + "<p style=\"color:#78827c;font-size:12px;line-height:1.6;margin:0 0 18px;\">If you did not request this password reset, please ignore this email.</p>"
                + "<p style=\"color:#252525;font-size:13px;margin:0;\">Thank you,<br/><strong>SHOPORA Team.</strong></p>"
                + "</div>";

        if (!brevoApiKey.isBlank() || !brevoSenderEmail.isBlank()) {
            sendViaBrevo(toEmail, subject, plainText, htmlBody);
            return;
        }

        ensureSmtpConfigured();
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            String sender = (fromAddress != null && !fromAddress.isBlank()) ? fromAddress : mailUsername;
            helper.setFrom(sender);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(plainText, htmlBody);
            mailSender.send(message);
            log.info("Password reset OTP email dispatched via Gmail SMTP.");
        } catch (MailAuthenticationException authEx) {
            log.error("Gmail SMTP authentication failed. Check MAIL_USERNAME and Gmail App Password.");
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Gmail SMTP authentication failed. Please verify MAIL_USERNAME and your 16-character Gmail App Password."
            );
        } catch (MailException mailEx) {
            log.error("Gmail SMTP delivery failed ({}).", mailEx.getClass().getSimpleName());
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to send OTP via Gmail SMTP server. Check your internet connection and SMTP settings."
            );
        } catch (Exception ex) {
            log.error("Unexpected email error ({}).", ex.getClass().getSimpleName());
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to compose or send verification email."
            );
        }
    }

    private void sendViaBrevo(String toEmail, String subject, String plainText, String htmlBody) {
        if (brevoApiKey.isBlank() || brevoSenderEmail.isBlank()) {
            log.error("Brevo email delivery requires BREVO_API_KEY and BREVO_SENDER_EMAIL.");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email delivery is not configured.");
        }

        try {
            brevoClient.post()
                    .uri("/v3/smtp/email")
                    .header("api-key", brevoApiKey.trim())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "sender", Map.of("name", "SHOPORA", "email", brevoSenderEmail.trim()),
                            "to", List.of(Map.of("email", toEmail)),
                            "subject", subject,
                            "textContent", plainText,
                            "htmlContent", htmlBody))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Password reset OTP email accepted by Brevo.");
        } catch (RestClientResponseException ex) {
            log.error("Brevo OTP email request returned HTTP {}.", ex.getStatusCode().value());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to send verification email.");
        } catch (RestClientException ex) {
            log.error("Brevo OTP email request failed ({}).", ex.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to send verification email.");
        }
    }
}
