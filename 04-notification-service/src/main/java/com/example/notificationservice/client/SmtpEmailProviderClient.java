package com.example.notificationservice.client;

import jakarta.annotation.PostConstruct;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Delivers email through an authenticated SMTP server using STARTTLS.
 *
 * <p>Selected when {@code email.provider=smtp}. Credentials are supplied through Spring's
 * {@code spring.mail.*} properties and are never logged.
 */
@Component
@ConditionalOnProperty(name = "email.provider", havingValue = "smtp")
public class SmtpEmailProviderClient implements EmailProviderClient {

    private static final Logger log = LoggerFactory.getLogger(SmtpEmailProviderClient.class);

    private final JavaMailSender mailSender;
    private final String host;
    private final String username;
    private final String password;

    public SmtpEmailProviderClient(JavaMailSender mailSender,
                                   @Value("${spring.mail.host:}") String host,
                                   @Value("${spring.mail.username:}") String username,
                                   @Value("${spring.mail.password:}") String password) {
        this.mailSender = mailSender;
        this.host = host;
        this.username = username;
        this.password = password;
    }

    @PostConstruct
    void initialiseClient() {
        requireConfigured(host, "spring.mail.host");
        requireConfigured(username, "spring.mail.username");
        requireConfigured(password, "spring.mail.password");
        log.info("SMTP email provider initialised for {}", host);
    }

    private void requireConfigured(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "email.provider=smtp requires " + propertyName + " to be set. Set it in the process "
                            + "environment, or switch email.provider back to 'logging'.");
        }
    }

    @Override
    public void send(String userEmail, String subject, String htmlContent) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(username);
            helper.setTo(userEmail);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            mailSender.send(message);
            log.info("SUCCESS: Email dispatched via SMTP. To: [{}], Subject: {}", userEmail, subject);
        } catch (MessagingException | MailException e) {
            throw new RuntimeException("SMTP email send failed: " + e.getMessage(), e);
        }
    }
}
