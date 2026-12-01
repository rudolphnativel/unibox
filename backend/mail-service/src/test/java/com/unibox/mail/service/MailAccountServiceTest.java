package com.unibox.mail.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.unibox.mail.dto.request.MailAccountRequest;
import com.unibox.mail.dto.response.ConnectionTestResponse;
import com.unibox.mail.entity.MailAccount;
import com.unibox.mail.exception.InvalidMailAccountException;
import com.unibox.mail.exception.MailAccountNotFoundException;
import com.unibox.mail.mapper.MailAccountMapperImpl;
import com.unibox.mail.model.MailProvider;
import com.unibox.mail.model.TransportSecurity;
import com.unibox.mail.repository.MailAccountRepository;
import com.unibox.mail.security.CredentialCipher;
import com.unibox.mail.security.HostGuard;
import com.unibox.mail.transport.ConnectionCheck;
import com.unibox.mail.transport.MailConnector;
import com.unibox.mail.transport.MailServerSettings;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class MailAccountServiceTest {

    private static final UUID OWNER = UUID.randomUUID();

    @Mock private MailAccountRepository repository;
    @Mock private CredentialCipher cipher;
    @Mock private HostGuard hostGuard;
    @Mock private MailConnector connector;

    private MailAccountService service;

    @BeforeEach
    void setUp() {
        service =
                new MailAccountService(
                        repository, new MailAccountMapperImpl(), cipher, hostGuard, connector);
    }

    @Test
    void storesTheOwnerFromTheTokenAndTheEncryptedPassword() {
        when(cipher.encrypt("app-password", OWNER)).thenReturn("v1:encrypted");
        when(repository.save(any(MailAccount.class))).thenAnswer(call -> call.getArgument(0));

        service.create(OWNER, request("app-password"));

        ArgumentCaptor<MailAccount> saved = ArgumentCaptor.forClass(MailAccount.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo(OWNER);
        assertThat(saved.getValue().getEncryptedPassword()).isEqualTo("v1:encrypted");
        assertThat(saved.getValue().getEmailAddress()).isEqualTo("jane@example.com");
    }

    @Test
    void requiresAPasswordOnCreation() {
        assertThatThrownBy(() -> service.create(OWNER, request(" ")))
                .isInstanceOf(InvalidMailAccountException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void keepsTheStoredPasswordWhenTheUpdateLeavesItEmpty() {
        MailAccount account = new MailAccount();
        account.setUserId(OWNER);
        account.setEmailAddress("jane@example.com");
        account.setEncryptedPassword("v1:original");
        UUID id = UUID.randomUUID();
        when(repository.findByIdAndUserId(id, OWNER)).thenReturn(Optional.of(account));

        service.update(OWNER, id, request(null));

        assertThat(account.getEncryptedPassword()).isEqualTo("v1:original");
        verify(cipher, never()).encrypt(any(), any());
    }

    @Test
    void hidesAccountsOfOtherUsers() {
        UUID id = UUID.randomUUID();
        when(repository.findByIdAndUserId(eq(id), eq(OWNER))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(OWNER, id))
                .isInstanceOf(MailAccountNotFoundException.class);
    }

    @Test
    void refusesToRenameAnAccountToAnAddressAlreadyConnected() {
        MailAccount account = existing();
        UUID id = UUID.randomUUID();
        when(repository.findByIdAndUserId(id, OWNER)).thenReturn(Optional.of(account));
        when(repository.existsByUserIdAndEmailAddress(OWNER, "other@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.update(OWNER, id, request(null, "other@example.com")))
                .isInstanceOf(InvalidMailAccountException.class);
    }

    @Test
    void deletesOnlyAnAccountOfTheOwner() {
        MailAccount account = existing();
        UUID id = UUID.randomUUID();
        when(repository.findByIdAndUserId(id, OWNER)).thenReturn(Optional.of(account));

        service.delete(OWNER, id);

        verify(repository).delete(account);
    }

    @Test
    void listsTheAccountsOfTheOwner() {
        when(repository.findByUserIdOrderByLabelAsc(OWNER)).thenReturn(List.of(existing()));

        assertThat(service.list(OWNER))
                .extracting("emailAddress")
                .containsExactly("jane@example.com");
    }

    @Test
    void testsASavedAccountWithItsDecryptedPassword() {
        MailAccount account = existing();
        UUID id = UUID.randomUUID();
        when(repository.findByIdAndUserId(id, OWNER)).thenReturn(Optional.of(account));
        when(cipher.decrypt("v1:original", OWNER)).thenReturn("app-password");
        when(connector.checkSmtp(any())).thenReturn(ConnectionCheck.success());
        when(connector.checkImap(any()))
                .thenReturn(ConnectionCheck.failure("Authentication failed."));

        ConnectionTestResponse result = service.test(OWNER, id);

        assertThat(result.smtpOk()).isTrue();
        assertThat(result.imapOk()).isFalse();
        assertThat(result.imapError()).isEqualTo("Authentication failed.");
        ArgumentCaptor<MailServerSettings> smtp = ArgumentCaptor.forClass(MailServerSettings.class);
        verify(connector).checkSmtp(smtp.capture());
        assertThat(smtp.getValue().password()).isEqualTo("app-password");
    }

    @Test
    void testsSettingsBeforeTheyAreSaved() {
        when(connector.checkSmtp(any())).thenReturn(ConnectionCheck.success());
        when(connector.checkImap(any())).thenReturn(ConnectionCheck.success());

        ConnectionTestResponse result = service.test(request("app-password"));

        assertThat(result.smtpOk()).isTrue();
        assertThat(result.imapOk()).isTrue();
    }

    private static MailAccount existing() {
        MailAccount account = new MailAccount();
        account.setUserId(OWNER);
        account.setEmailAddress("jane@example.com");
        account.setEncryptedPassword("v1:original");
        account.setSmtpHost("smtp.example.com");
        account.setSmtpPort(465);
        account.setSmtpSecurity(TransportSecurity.SSL);
        account.setImapHost("imap.example.com");
        account.setImapPort(993);
        account.setImapSecurity(TransportSecurity.SSL);
        account.setUsername("jane@example.com");
        return account;
    }

    private static MailAccountRequest request(String password) {
        return request(password, "Jane@Example.com");
    }

    private static MailAccountRequest request(String password, String emailAddress) {
        return new MailAccountRequest(
                "Work",
                emailAddress,
                "Jane",
                MailProvider.CUSTOM,
                "smtp.example.com",
                465,
                TransportSecurity.SSL,
                "imap.example.com",
                993,
                TransportSecurity.SSL,
                "jane@example.com",
                password);
    }
}
