package com.unibox.auth.service;

import com.unibox.auth.dto.request.RegisterRequest;
import com.unibox.auth.dto.request.VerifyEmailRequest;
import com.unibox.auth.entity.TokenPurpose;
import com.unibox.auth.entity.User;
import com.unibox.auth.mapper.UserMapper;
import com.unibox.auth.notification.AccountEmail;
import com.unibox.auth.repository.UserRepository;
import com.unibox.auth.security.PasswordPolicy;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final OneTimeTokenService tokenService;
    private final ApplicationEventPublisher events;

    public RegistrationService(
            UserRepository userRepository,
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            PasswordPolicy passwordPolicy,
            OneTimeTokenService tokenService,
            ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
        this.tokenService = tokenService;
        this.events = events;
    }

    /**
     * Registers an account or, if the address is taken, warns its owner by email. The caller gets
     * the same answer in both cases so that registration cannot reveal existing accounts.
     */
    @Transactional
    public void register(RegisterRequest request) {
        User candidate = userMapper.toEntity(request);
        passwordPolicy.check(request.password(), candidate.getEmail());
        // Hashing before the lookup keeps the response time independent of the outcome.
        String passwordHash = passwordEncoder.encode(request.password());

        Optional<User> existing = userRepository.findByEmail(candidate.getEmail());
        if (existing.isPresent()) {
            User user = existing.get();
            if (user.isActive()) {
                events.publishEvent(new AccountEmail.AccountAlreadyExists(user.getEmail()));
            } else {
                // Unverified account: only the mailbox owner can finish it, so the latest password
                // wins.
                user.setPasswordHash(passwordHash);
                sendVerification(user);
            }
            return;
        }

        candidate.setPasswordHash(passwordHash);
        sendVerification(userRepository.save(candidate));
    }

    @Transactional
    public void verifyEmail(VerifyEmailRequest request) {
        tokenService.consume(request.token(), TokenPurpose.EMAIL_VERIFICATION).activate();
    }

    private void sendVerification(User user) {
        String token = tokenService.issue(user, TokenPurpose.EMAIL_VERIFICATION);
        events.publishEvent(new AccountEmail.VerifyEmail(user.getEmail(), token));
    }
}
