package com.unibox.mail.dto.request;

import com.unibox.mail.model.MailProvider;
import com.unibox.mail.model.TransportSecurity;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Settings of a mail account. On update the password may be left empty to keep the current one. */
public record MailAccountRequest(
        @NotBlank @Size(max = 60) String label,
        @NotBlank @Email @Size(max = 254) String emailAddress,
        @Size(max = 100) String displayName,
        @NotNull MailProvider provider,
        @NotBlank @Pattern(regexp = HOSTNAME) String smtpHost,
        @NotNull @Min(1) @Max(65535) Integer smtpPort,
        @NotNull TransportSecurity smtpSecurity,
        @NotBlank @Pattern(regexp = HOSTNAME) String imapHost,
        @NotNull @Min(1) @Max(65535) Integer imapPort,
        @NotNull TransportSecurity imapSecurity,
        @NotBlank @Size(max = 254) String username,
        @Size(max = 256) @Schema(format = "password") String password) {

    public static final String HOSTNAME =
            "^(?=.{1,253}$)[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
                    + "(\\.[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*$";

    @Override
    public String toString() {
        return "MailAccountRequest[emailAddress=" + emailAddress + ", password=***]";
    }
}
