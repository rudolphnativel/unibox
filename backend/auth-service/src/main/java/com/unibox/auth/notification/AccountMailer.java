package com.unibox.auth.notification;

import com.unibox.auth.config.AuthProperties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * Sends account emails once the transaction that requested them has committed, so that a rollback
 * never produces an email pointing to data that does not exist.
 */
@Component
public class AccountMailer {

    private static final Logger log = LoggerFactory.getLogger(AccountMailer.class);

    private final JavaMailSender mailSender;
    private final AuthProperties properties;

    public AccountMailer(JavaMailSender mailSender, AuthProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void send(AccountEmail email) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.mailFrom());
        message.setTo(email.recipient());
        switch (email) {
            case AccountEmail.VerifyEmail verify -> {
                message.setSubject("Confirm your Unibox account");
                message.setText(
                        """
                        Welcome to Unibox.

                        Confirm your email address by opening this link within %d minutes:
                        %s

                        If you did not create an account, ignore this email.
                        """
                                .formatted(
                                        properties.verificationTokenTtl().toMinutes(),
                                        link("/verify-email", verify.token())));
            }
            case AccountEmail.AccountAlreadyExists ignored -> {
                message.setSubject("Someone tried to create a Unibox account with your address");
                message.setText(
                        """
                        An account already exists for this email address.

                        If you forgot your password, reset it here:
                        %s

                        If this was not you, you can ignore this email.
                        """
                                .formatted(link("/forgot-password", null)));
            }
            case AccountEmail.ResetPassword reset -> {
                message.setSubject("Reset your Unibox password");
                message.setText(
                        """
                        Open this link within %d minutes to choose a new password:
                        %s

                        If you did not ask for a reset, ignore this email: your password stays the same.
                        """
                                .formatted(
                                        properties.passwordResetTokenTtl().toMinutes(),
                                        link("/reset-password", reset.token())));
            }
            case AccountEmail.PasswordChanged ignored -> {
                message.setSubject("Your Unibox password was changed");
                message.setText(
                        """
                        Your password was just changed and every session was signed out.

                        If this was not you, reset your password immediately:
                        %s
                        """
                                .formatted(link("/forgot-password", null)));
            }
        }
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            log.warn(
                    "Could not send {} email: {}",
                    email.getClass().getSimpleName(),
                    exception.getMessage());
        }
    }

    private String link(String path, String token) {
        URI base = properties.frontendBaseUrl();
        UriComponentsBuilder builder = UriComponentsBuilder.fromUri(base).path(path);
        if (token != null) {
            builder.queryParam("token", token);
        }
        return builder.build().encode().toUriString();
    }
}
