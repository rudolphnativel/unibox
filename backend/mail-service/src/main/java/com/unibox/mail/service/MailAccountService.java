package com.unibox.mail.service;

import com.unibox.mail.dto.request.MailAccountRequest;
import com.unibox.mail.dto.response.ConnectionTestResponse;
import com.unibox.mail.dto.response.MailAccountResponse;
import com.unibox.mail.entity.MailAccount;
import com.unibox.mail.exception.InvalidMailAccountException;
import com.unibox.mail.exception.MailAccountNotFoundException;
import com.unibox.mail.mapper.MailAccountMapper;
import com.unibox.mail.repository.MailAccountRepository;
import com.unibox.mail.security.CredentialCipher;
import com.unibox.mail.security.HostGuard;
import com.unibox.mail.transport.ConnectionCheck;
import com.unibox.mail.transport.MailConnector;
import com.unibox.mail.transport.MailServerSettings;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class MailAccountService {

    private static final Logger securityLog = LoggerFactory.getLogger("security");

    private final MailAccountRepository repository;
    private final MailAccountMapper mapper;
    private final CredentialCipher cipher;
    private final HostGuard hostGuard;
    private final MailConnector connector;

    public MailAccountService(
            MailAccountRepository repository,
            MailAccountMapper mapper,
            CredentialCipher cipher,
            HostGuard hostGuard,
            MailConnector connector) {
        this.repository = repository;
        this.mapper = mapper;
        this.cipher = cipher;
        this.hostGuard = hostGuard;
        this.connector = connector;
    }

    @Transactional(readOnly = true)
    public List<MailAccountResponse> list(UUID userId) {
        return repository.findByUserIdOrderByLabelAsc(userId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MailAccountResponse get(UUID userId, UUID accountId) {
        return mapper.toResponse(find(userId, accountId));
    }

    @Transactional
    public MailAccountResponse create(UUID userId, MailAccountRequest request) {
        requirePassword(request);
        checkHosts(request);
        MailAccount account = mapper.toEntity(request);
        if (repository.existsByUserIdAndEmailAddress(userId, account.getEmailAddress())) {
            throw new InvalidMailAccountException("This address is already connected.");
        }
        account.setUserId(userId);
        account.setEncryptedPassword(cipher.encrypt(request.password(), userId));
        MailAccount saved = repository.save(account);
        securityLog.info("event=mail_account_added userId={} accountId={}", userId, saved.getId());
        return mapper.toResponse(saved);
    }

    /** An empty password keeps the stored one. */
    @Transactional
    public MailAccountResponse update(UUID userId, UUID accountId, MailAccountRequest request) {
        checkHosts(request);
        MailAccount account = find(userId, accountId);
        String previousAddress = account.getEmailAddress();
        mapper.update(request, account);
        if (!account.getEmailAddress().equals(previousAddress)
                && repository.existsByUserIdAndEmailAddress(userId, account.getEmailAddress())) {
            throw new InvalidMailAccountException("This address is already connected.");
        }
        if (request.password() != null && !request.password().isBlank()) {
            account.setEncryptedPassword(cipher.encrypt(request.password(), userId));
        }
        return mapper.toResponse(account);
    }

    @Transactional
    public void delete(UUID userId, UUID accountId) {
        repository.delete(find(userId, accountId));
        securityLog.info("event=mail_account_removed userId={} accountId={}", userId, accountId);
    }

    /** Tests settings before they are saved. */
    public ConnectionTestResponse test(MailAccountRequest request) {
        requirePassword(request);
        checkHosts(request);
        return test(
                new MailServerSettings(
                        request.smtpHost(),
                        request.smtpPort(),
                        request.smtpSecurity(),
                        request.username(),
                        request.password()),
                new MailServerSettings(
                        request.imapHost(),
                        request.imapPort(),
                        request.imapSecurity(),
                        request.username(),
                        request.password()));
    }

    @Transactional(readOnly = true)
    public ConnectionTestResponse test(UUID userId, UUID accountId) {
        MailAccount account = find(userId, accountId);
        return test(smtpSettings(account), imapSettings(account));
    }

    MailServerSettings smtpSettings(MailAccount account) {
        return new MailServerSettings(
                account.getSmtpHost(),
                account.getSmtpPort(),
                account.getSmtpSecurity(),
                account.getUsername(),
                cipher.decrypt(account.getEncryptedPassword(), account.getUserId()));
    }

    MailServerSettings imapSettings(MailAccount account) {
        return new MailServerSettings(
                account.getImapHost(),
                account.getImapPort(),
                account.getImapSecurity(),
                account.getUsername(),
                cipher.decrypt(account.getEncryptedPassword(), account.getUserId()));
    }

    MailAccount find(UUID userId, UUID accountId) {
        return repository
                .findByIdAndUserId(accountId, userId)
                .orElseThrow(MailAccountNotFoundException::new);
    }

    private ConnectionTestResponse test(MailServerSettings smtp, MailServerSettings imap) {
        ConnectionCheck smtpCheck = connector.checkSmtp(smtp);
        ConnectionCheck imapCheck = connector.checkImap(imap);
        return new ConnectionTestResponse(
                smtpCheck.ok(), smtpCheck.error(), imapCheck.ok(), imapCheck.error());
    }

    private void checkHosts(MailAccountRequest request) {
        hostGuard.check(request.smtpHost(), request.smtpPort(), request.smtpSecurity());
        hostGuard.check(request.imapHost(), request.imapPort(), request.imapSecurity());
    }

    private static void requirePassword(MailAccountRequest request) {
        if (request.password() == null || request.password().isBlank()) {
            throw new InvalidMailAccountException("The password is required.");
        }
    }
}
