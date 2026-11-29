package com.ims.stockmanagement.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    @Mock
    private NotificationRepository notifications;

    @Mock
    private JavaMailSender mailSender;

    @Test
    void recordsInAppAlertAndSkipsMailWhenEmailIsDisabled() {
        when(notifications.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));
        NotificationService service = new NotificationService(notifications, mailSender, "", "", false);

        service.lowStock("Robotics kit", "KIT-1", 0);

        ArgumentCaptor<Notification> notification = ArgumentCaptor.forClass(Notification.class);
        verify(notifications).save(notification.capture());
        assertEquals("IN_APP", notification.getValue().getChannel());
        assertEquals(NotificationStatus.PENDING, notification.getValue().getStatus());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void emailDeliveryFailureIsRecordedWithoutEscapingNotificationDispatch() {
        when(notifications.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));
        org.mockito.Mockito.doThrow(new MailSendException("offline"))
                .when(mailSender).send(any(SimpleMailMessage.class));
        NotificationService service = new NotificationService(
                notifications, mailSender, "sender@example.org", "recipient@example.org", true);

        service.lowStock("Robotics kit", "KIT-1", 0);

        ArgumentCaptor<Notification> notification = ArgumentCaptor.forClass(Notification.class);
        verify(notifications).save(notification.capture());
        assertEquals(NotificationStatus.FAILED, notification.getValue().getStatus());
    }
}
