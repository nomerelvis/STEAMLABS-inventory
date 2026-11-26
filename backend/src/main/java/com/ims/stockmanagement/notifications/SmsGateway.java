package com.ims.stockmanagement.notifications;

public interface SmsGateway {
    void send(String recipient, String message);
}
