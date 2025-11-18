package com.DemoProjects.SplitMate.dto.response;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseResponse {
    private Long id;
    private Long groupId;
    private String description;
    private BigDecimal amount;
    private Long paidById;
    private String paidByName;
    private LocalDateTime expenseDate;
    private LocalDateTime createdAt;
}