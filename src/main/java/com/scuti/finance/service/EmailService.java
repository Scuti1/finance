package com.scuti.finance.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendOtpEmail(String to, String otp) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setTo(to);
            helper.setSubject("Password Reset OTP");

            String emailContent = String.format(
                "<div style='font-family: Arial, sans-serif; padding: 20px; max-width: 600px; margin: 0 auto;'>" +
                "<h2 style='color: #333;'>Password Reset Request</h2>" +
                "<p>You have requested to reset your password. Please use the following OTP to complete the process:</p>" +
                "<h3 style='background-color: #f2f2f2; padding: 10px; text-align: center; font-size: 24px;'>%s</h3>" +
                "<p>This OTP is valid for 5 minutes.</p>" +
                "<p>If you did not request a password reset, please ignore this email or contact support if you have concerns.</p>" +
                "<p>Regards,<br>Finance App Team</p>" +
                "</div>",
                otp
            );

            helper.setText(emailContent, true);

            mailSender.send(message);
            log.info("OTP email sent successfully to: {}", to);
        } catch (MessagingException e) {
            log.error("Failed to send OTP email to: {}", to, e);
            throw new RuntimeException("Failed to send OTP email", e);
        }
    }
}
