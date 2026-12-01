package com.unibox.mail.entity;

import com.unibox.mail.model.MailProvider;
import com.unibox.mail.model.TransportSecurity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

/** A mailbox connected by a user. The password is stored encrypted, never in clear. */
@Entity
@Table(name = "mail_accounts")
public class MailAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, length = 60)
    private String label;

    @Column(name = "email_address", nullable = false, length = 254)
    private String emailAddress;

    @Column(name = "display_name", length = 100)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MailProvider provider;

    @Column(name = "smtp_host", nullable = false, length = 253)
    private String smtpHost;

    @Column(name = "smtp_port", nullable = false)
    private int smtpPort;

    @Enumerated(EnumType.STRING)
    @Column(name = "smtp_security", nullable = false, length = 10)
    private TransportSecurity smtpSecurity;

    @Column(name = "imap_host", nullable = false, length = 253)
    private String imapHost;

    @Column(name = "imap_port", nullable = false)
    private int imapPort;

    @Enumerated(EnumType.STRING)
    @Column(name = "imap_security", nullable = false, length = 10)
    private TransportSecurity imapSecurity;

    @Column(nullable = false, length = 254)
    private String username;

    @Column(name = "encrypted_password", nullable = false)
    private String encryptedPassword;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "uid_validity")
    private Long uidValidity;

    @Column(name = "last_uid", nullable = false)
    private long lastUid;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version private long version;

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getEmailAddress() {
        return emailAddress;
    }

    public void setEmailAddress(String emailAddress) {
        this.emailAddress = emailAddress;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public MailProvider getProvider() {
        return provider;
    }

    public void setProvider(MailProvider provider) {
        this.provider = provider;
    }

    public String getSmtpHost() {
        return smtpHost;
    }

    public void setSmtpHost(String smtpHost) {
        this.smtpHost = smtpHost;
    }

    public int getSmtpPort() {
        return smtpPort;
    }

    public void setSmtpPort(int smtpPort) {
        this.smtpPort = smtpPort;
    }

    public TransportSecurity getSmtpSecurity() {
        return smtpSecurity;
    }

    public void setSmtpSecurity(TransportSecurity smtpSecurity) {
        this.smtpSecurity = smtpSecurity;
    }

    public String getImapHost() {
        return imapHost;
    }

    public void setImapHost(String imapHost) {
        this.imapHost = imapHost;
    }

    public int getImapPort() {
        return imapPort;
    }

    public void setImapPort(int imapPort) {
        this.imapPort = imapPort;
    }

    public TransportSecurity getImapSecurity() {
        return imapSecurity;
    }

    public void setImapSecurity(TransportSecurity imapSecurity) {
        this.imapSecurity = imapSecurity;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEncryptedPassword() {
        return encryptedPassword;
    }

    public void setEncryptedPassword(String encryptedPassword) {
        this.encryptedPassword = encryptedPassword;
    }

    public Instant getLastSyncAt() {
        return lastSyncAt;
    }

    public void setLastSyncAt(Instant lastSyncAt) {
        this.lastSyncAt = lastSyncAt;
    }

    public Long getUidValidity() {
        return uidValidity;
    }

    public long getLastUid() {
        return lastUid;
    }

    /** Remembers how far the inbox was read; a new UIDVALIDITY restarts the numbering. */
    public void recordSync(long uidValidity, long lastUid, Instant at) {
        this.uidValidity = uidValidity;
        this.lastUid = lastUid;
        this.lastSyncAt = at;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof MailAccount account && id != null && id.equals(account.id);
    }

    @Override
    public int hashCode() {
        return MailAccount.class.hashCode();
    }
}
