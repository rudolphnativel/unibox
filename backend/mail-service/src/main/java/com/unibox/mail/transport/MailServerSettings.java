package com.unibox.mail.transport;

import com.unibox.mail.model.TransportSecurity;

public record MailServerSettings(
        String host, int port, TransportSecurity security, String username, String password) {

    @Override
    public String toString() {
        return "MailServerSettings[host=" + host + ", port=" + port + ", password=***]";
    }
}
