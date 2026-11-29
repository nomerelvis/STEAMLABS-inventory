package com.ims.stockmanagement.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository notifications;
    private final JavaMailSender mailSender;
    private final String senderAddress;
    private final String inventoryRecipient;
    private final boolean emailEnabled;

    public NotificationService(
            NotificationRepository notifications,
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String senderAddress,
            @Value("${NOTIFICATION_EMAIL:}") String inventoryRecipient,
            @Value("${app.notifications.email-enabled:false}") boolean emailEnabled) {
        this.notifications = notifications;
        this.mailSender = mailSender;
        this.senderAddress = senderAddress;
        this.inventoryRecipient = inventoryRecipient;
        this.emailEnabled = emailEnabled;
    }

    @Async
    @Transactional
    public void lowStock(String itemName, String sku, int quantity) {
        dispatch(inventoryRecipient, "Low stock: " + itemName,
                "Stock for item " + sku + " is at or below its reorder level. Quantity: " + quantity);
    }

    @Async
    @Transactional
    public void overdueLoan(String recipient, long loanId, String sku) {
        dispatch(recipient, "Overdue inventory loan",
                "Loan " + loanId + " for item " + sku + " is overdue.");
    }

    @Async
    @Transactional
    public void claimStatus(String recipient, long claimId, String status) {
        dispatch(recipient, "Reimbursement claim update",
                "Reimbursement claim " + claimId + " status changed to " + status + ".");
    }

    private void dispatch(String recipient, String subject, String body) {
        boolean hasEmailRecipient = recipient != null && !recipient.isBlank();
        Notification notification = notifications.save(new Notification(
                hasEmailRecipient ? recipient : "IN_APP",
                emailEnabled && hasEmailRecipient ? "EMAIL" : "IN_APP",
                subject, body));
        if (!emailEnabled || !hasEmailRecipient) {
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (!senderAddress.isBlank()) {
                message.setFrom(senderAddress);
            }
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            notification.markSent();
        } catch (MailException exception) {
            notification.markFailed();
            LOGGER.warn("Email notification {} could not be delivered.", notification.getId());
        }
    }
}
