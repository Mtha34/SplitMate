package com.DemoProjects.SplitMate.dto.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Message sent when an expense is created/updated/deleted
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseNotificationMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    private String eventType; // EXPENSE_CREATED, EXPENSE_UPDATED, EXPENSE_DELETED
    private Long expenseId;
    private Long groupId;
    private String groupName;
    private String description;
    private BigDecimal amount;
    private String paidByName;
    private String paidByEmail;
    private List<String> memberEmails; // All group members' emails
    private LocalDateTime timestamp;
}