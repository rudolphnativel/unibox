package com.unibox.mail.transport;

public record ConnectionCheck(boolean ok, String error) {

    public static ConnectionCheck success() {
        return new ConnectionCheck(true, null);
    }

    public static ConnectionCheck failure(String error) {
        return new ConnectionCheck(false, error);
    }
}
