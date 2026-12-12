package com.example.ecom.backend.service.email.impl;

import com.example.ecom.backend.service.email.EmailService;
import com.example.ecom.backend.service.email.template.EmailTemplates;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:${spring.mail.username:noreply@ecom.com}}")
    private String fromEmail;

    @Value("${app.mail.from-name:E-Commerce App}")
    private String fromName;

    public EmailServiceImpl(@Autowired(required = false) JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async
    @Override
    public void sendVerificationOtp(String toEmail, String fullName, String otpCode) {
        String subject = "Mã xác thực đăng ký tài khoản - " + fromName;
        String htmlContent = EmailTemplates.otpEmail(fromName, fullName, otpCode);
        sendHtmlEmail(toEmail, subject, htmlContent);
    }

    @Async
    @Override
    public void sendWelcomeEmail(String toEmail, String fullName) {
        String subject = "Chào mừng bạn đến với " + fromName + "!";
        String htmlContent = EmailTemplates.welcomeEmail(fromName, fullName);
        sendHtmlEmail(toEmail, subject, htmlContent);
    }

    @Async
    @Override
    public void sendHtmlEmail(String toEmail, String subject, String htmlContent) {
        if (mailSender == null) {
            log.warn("JavaMailSender chưa được cấu hình. Không thể gửi mail tới {}. Tiêu đề: {}", toEmail, subject);
            log.info("Nội dung mail giả lập (dev mode):\n{}", htmlContent);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(new InternetAddress(fromEmail, fromName, "UTF-8"));
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("Đã gửi email SMTP thành công tới {}", toEmail);
        } catch (Exception e) {
            log.error("Lỗi khi gửi email SMTP tới {}: {}", toEmail, e.getMessage(), e);
        }
    }
}
