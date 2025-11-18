package com.DemoProjects.SplitMate.dto.request;

import com.DemoProjects.SplitMate.enums.SplitType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SplitRequest {
    @NotNull
    private Long userId;

    private BigDecimal amount;

    private BigDecimal percentage;

    @NotNull
    private SplitType splitType;
}