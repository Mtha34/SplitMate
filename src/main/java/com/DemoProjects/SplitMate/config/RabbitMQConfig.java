package com.DemoProjects.SplitMate.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // Queue Names
    public static final String EXPENSE_NOTIFICATION_QUEUE = "expense.notification.queue";
    public static final String EMAIL_QUEUE = "email.queue";

    // Exchange Names
    public static final String EXPENSE_EXCHANGE = "expense.exchange";
    public static final String NOTIFICATION_EXCHANGE = "notification.exchange";

    // Routing Keys
    public static final String EXPENSE_CREATED_KEY = "expense.created";
    public static final String EXPENSE_UPDATED_KEY = "expense.updated";
    public static final String EXPENSE_DELETED_KEY = "expense.deleted";
    public static final String EMAIL_KEY = "email.send";

    // Dead Letter Queue Configuration
    public static final String EXPENSE_DLQ = "expense.dlq";
    public static final String EMAIL_DLQ = "email.dlq";
    public static final String DLX_EXCHANGE = "dlx.exchange";

    // ============== EXPENSE QUEUES ==============

    /**
     * Main queue for expense notifications
     * Messages that fail after retries go to DLQ
     */
    @Bean
    public Queue expenseNotificationQueue() {
        return QueueBuilder.durable(EXPENSE_NOTIFICATION_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "expense.dlq")
                .build();
    }

    /**
     * Dead Letter Queue for failed expense notifications
     */
    @Bean
    public Queue expenseDeadLetterQueue() {
        return QueueBuilder.durable(EXPENSE_DLQ).build();
    }

    // ============== EMAIL QUEUES ==============

    /**
     * Queue for email sending
     * Messages that fail after retries go to DLQ
     */
    @Bean
    public Queue emailQueue() {
        return QueueBuilder.durable(EMAIL_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "email.dlq")
                .build();
    }

    /**
     * Dead Letter Queue for failed emails
     */
    @Bean
    public Queue emailDeadLetterQueue() {
        return QueueBuilder.durable(EMAIL_DLQ).build();
    }

    // ============== EXCHANGES ==============

    /**
     * Topic exchange for expense-related events
     * Routes messages based on routing key patterns
     */
    @Bean
    public TopicExchange expenseExchange() {
        return new TopicExchange(EXPENSE_EXCHANGE);
    }

    /**
     * Direct exchange for notification services
     */
    @Bean
    public DirectExchange notificationExchange() {
        return new DirectExchange(NOTIFICATION_EXCHANGE);
    }

    /**
     * Dead Letter Exchange
     */
    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DLX_EXCHANGE);
    }

    // ============== BINDINGS ==============

    /**
     * Bind expense notification queue to expense exchange
     * Listens to all expense.* routing keys
     */
    @Bean
    public Binding expenseNotificationBinding(Queue expenseNotificationQueue,
                                              TopicExchange expenseExchange) {
        return BindingBuilder
                .bind(expenseNotificationQueue)
                .to(expenseExchange)
                .with("expense.*"); // expense.created, expense.updated, etc.
    }

    /**
     * Bind email queue to notification exchange
     */
    @Bean
    public Binding emailBinding(Queue emailQueue,
                                DirectExchange notificationExchange) {
        return BindingBuilder
                .bind(emailQueue)
                .to(notificationExchange)
                .with(EMAIL_KEY);
    }

    /**
     * Bind expense DLQ to dead letter exchange
     */
    @Bean
    public Binding expenseDlqBinding(Queue expenseDeadLetterQueue,
                                     DirectExchange deadLetterExchange) {
        return BindingBuilder
                .bind(expenseDeadLetterQueue)
                .to(deadLetterExchange)
                .with("expense.dlq");
    }

    /**
     * Bind email DLQ to dead letter exchange
     */
    @Bean
    public Binding emailDlqBinding(Queue emailDeadLetterQueue,
                                   DirectExchange deadLetterExchange) {
        return BindingBuilder
                .bind(emailDeadLetterQueue)
                .to(deadLetterExchange)
                .with("email.dlq");
    }

    // ============== MESSAGE CONVERTER ==============

    /**
     * Converts Java objects to JSON and vice versa
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * Configure RabbitTemplate with JSON converter
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}