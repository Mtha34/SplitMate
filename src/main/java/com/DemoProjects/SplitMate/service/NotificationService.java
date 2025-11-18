package com.DemoProjects.SplitMate.service;

import com.DemoProjects.SplitMate.config.RabbitMQConfig;
import com.DemoProjects.SplitMate.dto.message.EmailMessage;
import com.DemoProjects.SplitMate.dto.message.ExpenseNotificationMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Consumes expense notification messages and publishes email messages
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final RabbitTemplate rabbitTemplate;

    /**
     * Listens to expense notification queue
     * Processes expense events and sends emails to group members
     */
    @RabbitListener(queues = RabbitMQConfig.EXPENSE_NOTIFICATION_QUEUE)
    public void handleExpenseNotification(ExpenseNotificationMessage message) {
        log.info("Received expense notification: {} for expense ID: {}",
                message.getEventType(), message.getExpenseId());

        try {
            // Process based on event type
            switch (message.getEventType()) {
                case "EXPENSE_CREATED":
                    handleExpenseCreated(message);
                    break;
                case "EXPENSE_UPDATED":
                    handleExpenseUpdated(message);
                    break;
                case "EXPENSE_DELETED":
                    handleExpenseDeleted(message);
                    break;
                default:
                    log.warn("Unknown event type: {}", message.getEventType());
            }

            log.info("Successfully processed notification for expense ID: {}", message.getExpenseId());

        } catch (Exception e) {
            log.error("Error processing expense notification: {}", e.getMessage(), e);
            throw e; // Rethrow to trigger retry or DLQ
        }
    }

    private void handleExpenseCreated(ExpenseNotificationMessage message) {
        log.info("Handling EXPENSE_CREATED event");

        // Send email to all group members
        for (String memberEmail : message.getMemberEmails()) {
            sendExpenseCreatedEmail(memberEmail, message);
        }
    }

    private void handleExpenseUpdated(ExpenseNotificationMessage message) {
        log.info("Handling EXPENSE_UPDATED event");

        // Send update notification to all members
        for (String memberEmail : message.getMemberEmails()) {
            sendExpenseUpdatedEmail(memberEmail, message);
        }
    }

    private void handleExpenseDeleted(ExpenseNotificationMessage message) {
        log.info("Handling EXPENSE_DELETED event");

        // Send deletion notification to all members
        for (String memberEmail : message.getMemberEmails()) {
            sendExpenseDeletedEmail(memberEmail, message);
        }
    }

    /**
     * Publishes email message to email queue
     */
    private void sendExpenseCreatedEmail(String toEmail, ExpenseNotificationMessage message) {
        String subject = String.format("New Expense Added: %s", message.getDescription());

        String body = String.format(
                "Hi,\n\n" +
                        "%s added a new expense in group '%s'.\n\n" +
                        "Details:\n" +
                        "Description: %s\n" +
                        "Amount: $%.2f\n" +
                        "Paid by: %s\n\n" +
                        "Login to your Splitwise account to view more details.\n\n" +
                        "Best regards,\n" +
                        "Splitwise Team",
                message.getPaidByName(),
                message.getGroupName(),
                message.getDescription(),
                message.getAmount(),
                message.getPaidByName()
        );

        EmailMessage emailMessage = EmailMessage.builder()
                .to(toEmail)
                .subject(subject)
                .body(body)
                .emailType(EmailMessage.EmailType.PLAIN_TEXT)
                .build();

        // Publish to email queue
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.NOTIFICATION_EXCHANGE,
                RabbitMQConfig.EMAIL_KEY,
                emailMessage
        );

        log.info("Published email message to queue for: {}", toEmail);
    }

    private void sendExpenseUpdatedEmail(String toEmail, ExpenseNotificationMessage message) {
        String subject = String.format("Expense Updated: %s", message.getDescription());

        String body = String.format(
                "Hi,\n\n" +
                        "An expense has been updated in group '%s'.\n\n" +
                        "Details:\n" +
                        "Description: %s\n" +
                        "Amount: $%.2f\n\n" +
                        "Login to your account to view the changes.\n\n" +
                        "Best regards,\n" +
                        "Splitwise Team",
                message.getGroupName(),
                message.getDescription(),
                message.getAmount()
        );

        EmailMessage emailMessage = EmailMessage.builder()
                .to(toEmail)
                .subject(subject)
                .body(body)
                .emailType(EmailMessage.EmailType.PLAIN_TEXT)
                .build();

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.NOTIFICATION_EXCHANGE,
                RabbitMQConfig.EMAIL_KEY,
                emailMessage
        );
    }

    private void sendExpenseDeletedEmail(String toEmail, ExpenseNotificationMessage message) {
        String subject = String.format("Expense Deleted: %s", message.getDescription());

        String body = String.format(
                "Hi,\n\n" +
                        "An expense has been deleted in group '%s'.\n\n" +
                        "Deleted Expense: %s\n" +
                        "Amount: $%.2f\n\n" +
                        "Best regards,\n" +
                        "Splitwise Team",
                message.getGroupName(),
                message.getDescription(),
                message.getAmount()
        );

        EmailMessage emailMessage = EmailMessage.builder()
                .to(toEmail)
                .subject(subject)
                .body(body)
                .emailType(EmailMessage.EmailType.PLAIN_TEXT)
                .build();

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.NOTIFICATION_EXCHANGE,
                RabbitMQConfig.EMAIL_KEY,
                emailMessage
        );
    }
}