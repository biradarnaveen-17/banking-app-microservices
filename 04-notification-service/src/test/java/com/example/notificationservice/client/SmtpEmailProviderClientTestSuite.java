package com.example.notificationservice.client;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SmtpEmailProviderClientTestSuite {

    private static final String HOST = "smtp.gmail.com";
    private static final String USERNAME = "sender@example.com";
    private static final String PASSWORD = "test-app-password";

    private JavaMailSender mailSender;
    private SmtpEmailProviderClient client;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        client = new SmtpEmailProviderClient(mailSender, HOST, USERNAME, PASSWORD);
    }

    @Test
    @DisplayName("SMTP sends an HTML message from the configured account")
    void send_configuredMessage_sendsHtmlEmail() throws Exception {
        client.send("customer@example.com", "Your verification code", "<p>Use 123456</p>");

        var message = org.mockito.ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(message.capture());
        assertThat(message.getValue().getFrom()[0].toString()).contains(USERNAME);
        assertThat(message.getValue().getAllRecipients()[0].toString()).isEqualTo("customer@example.com");
        assertThat(message.getValue().getSubject()).isEqualTo("Your verification code");
        assertThat(message.getValue().getContent().toString()).contains("<p>Use 123456</p>");
    }

    @Test
    @DisplayName("SMTP startup rejects missing credentials without contacting the server")
    void initialiseClient_missingPassword_failsWithPropertyName() {
        var misconfigured = new SmtpEmailProviderClient(mailSender, HOST, USERNAME, " ");

        assertThatThrownBy(misconfigured::initialiseClient)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("spring.mail.password");
    }

    @Test
    @DisplayName("SMTP transport failures remain retryable")
    void send_transportFailure_throwsRuntimeException() {
        doThrow(new MailSendException("connection failed")).when(mailSender).send(any(MimeMessage.class));

        assertThatThrownBy(() -> client.send("customer@example.com", "Subject", "<p>Body</p>"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("SMTP email send failed");
    }

    @Test
    @DisplayName("A fully configured SMTP provider initialises")
    void initialiseClient_allRequiredPropertiesSet_completesWithoutThrowing() {
        assertThatCode(client::initialiseClient).doesNotThrowAnyException();
    }
}
