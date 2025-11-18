package com.DemoProjects.SplitMate.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class CreateExpenseRequest {
    @NotNull
    private Long groupId;

    @NotBlank
    @Size(min = 3, max = 255)
    private String description;

    @NotNull
    @DecimalMin(value = "0.01")
    private BigDecimal amount;

    @NotNull
    private Long paidBy;

    @NotNull
    private LocalDateTime expenseDate;

    @NotEmpty
    private List<SplitRequest> splits;
}