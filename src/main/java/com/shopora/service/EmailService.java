package com.shopora.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String smtpUser;

    @Value("${app.mail.from:no-reply@shopora.com}")
    private String fromAddress;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Sends the 6-digit OTP email via JavaMailSender using environment-configured SMTP credentials.
     * Never logs OTP values or SMTP passwords.
     */
    public void sendOtpEmail(String toEmail, String otpCode, String userName) {
        if (smtpUser == null || smtpUser.isBlank()) {
            // SMTP not configured in environment; skip network send without logging OTP
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject("SHOPORA — Your Password Reset Verification Code");
            String safeName = (userName == null || userName.isBlank()) ? "SHOPORA Member" : userName;
            helper.setText(
                    "<div style=\"font-family:'Manrope',Arial,sans-serif;max-width:520px;margin:0 auto;background:#f8f7f3;padding:32px;border:1px solid #dfe3df;\">"
                            + "<div style=\"font-weight:800;letter-spacing:0.19em;color:#244b3c;font-size:14px;margin-bottom:24px;\">SHOPORA</div>"
                            + "<h2 style=\"color:#252525;margin:0 0 12px;font-size:22px;\">Verify Your Email</h2>"
                            + "<p style=\"color:#5b655f;font-size:14px;line-height:1.6;\">Hello " + safeName + ", use the 6-digit verification code below to reset your SHOPORA password:</p>"
                            + "<div style=\"background:#244b3c;color:#ffffff;font-family:'DM Mono',monospace;font-size:28px;font-weight:700;letter-spacing:0.28em;text-align:center;padding:18px;margin:24px 0;border-radius:4px;\">"
                            + otpCode
                            + "</div>"
                            + "<p style=\"color:#78827c;font-size:12px;line-height:1.6;margin:0;\">This code expires in <strong>5 minutes</strong> and can only be used once.</p>"
                            + "</div>",
                    true
            );
            mailSender.send(message);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to send verification email via SMTP.", e);
        }
    }
}
