package com.ims.stockmanagement.notifications;

import org.springframework.stereotype.Component;

@Component
public class NoOpSmsGateway implements SmsGateway {
    @Override
    public void send(String recipient, String message) {
    }
}
