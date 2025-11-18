package com.DemoProjects.SplitMate.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BalanceResponse {
    private Long userId;
    private String name;
    private String email;
    private BigDecimal balance; // Positive = owed to them, Negative = they owe
}