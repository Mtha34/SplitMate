package com.DemoProjects.SplitMate.service;

import com.DemoProjects.SplitMate.config.RabbitMQConfig;
import com.DemoProjects.SplitMate.dto.message.EmailMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;


@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    /**
     * Listens to email queue and sends emails
     */
    @RabbitListener(queues = RabbitMQConfig.EMAIL_QUEUE)
    public void sendEmail(EmailMessage emailMessage) {
        log.info("Received email request for: {}", emailMessage.getTo());

        try {
            if (emailMessage.getEmailType() == EmailMessage.EmailType.HTML) {
                sendHtmlEmail(emailMessage);
            } else {
                sendPlainTextEmail(emailMessage);
            }

            log.info("Email sent successfully to: {}", emailMessage.getTo());

        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", emailMessage.getTo(), e.getMessage(), e);
            throw new RuntimeException("Email sending failed", e); // Triggers retry or DLQ
        }
    }


    private void sendPlainTextEmail(EmailMessage emailMessage) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(emailMessage.getTo());
        message.setSubject(emailMessage.getSubject());
        message.setText(emailMessage.getBody());
        message.setFrom("noreply@splitwise.com");

        mailSender.send(message);
    }


    private void sendHtmlEmail(EmailMessage emailMessage) throws MessagingException {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

        helper.setTo(emailMessage.getTo());
        helper.setSubject(emailMessage.getSubject());
        helper.setText(emailMessage.getBody(), true); // true = HTML
        helper.setFrom("noreply@splitwise.com");

        mailSender.send(mimeMessage);
    }
}