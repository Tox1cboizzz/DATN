package com.app.service;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

/**
 * Gửi mail HTML. Việc gửi chạy nền để không làm chậm request của người dùng,
 * lỗi gửi mail chỉ được ghi log chứ không làm hỏng nghiệp vụ chính.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String from;

    public void sendHtmlAsync(String to, String subject, String html) {
        sendHtmlAsync(List.of(to), subject, html);
    }

    public void sendHtmlAsync(List<String> recipients, String subject, String html) {
        CompletableFuture.runAsync(() -> {
            for (String to : recipients) {
                try {
                    MimeMessage message = mailSender.createMimeMessage();
                    MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
                    helper.setFrom(from, "Nhomsu Fashion");
                    helper.setTo(to);
                    helper.setSubject(subject);
                    helper.setText(html, true);
                    mailSender.send(message);
                } catch (Exception e) {
                    log.error("Không gửi được mail tới {}", to, e);
                }
            }
        });
    }
}
