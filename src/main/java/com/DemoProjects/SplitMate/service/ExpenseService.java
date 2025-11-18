package com.DemoProjects.SplitMate.service;

import com.DemoProjects.SplitMate.config.RabbitMQConfig;
import com.DemoProjects.SplitMate.dto.message.ExpenseNotificationMessage;
import com.DemoProjects.SplitMate.dto.request.CreateExpenseRequest;
import com.DemoProjects.SplitMate.dto.request.SplitRequest;
import com.DemoProjects.SplitMate.dto.response.BalanceResponse;
import com.DemoProjects.SplitMate.dto.response.ExpenseResponse;
import com.DemoProjects.SplitMate.entity.*;
import com.DemoProjects.SplitMate.enums.SplitType;
import com.DemoProjects.SplitMate.exception.ResourceNotFoundException;
import com.DemoProjects.SplitMate.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final ExpenseSplitRepository expenseSplitRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final RabbitTemplate rabbitTemplate;

    @Transactional
    public ExpenseResponse createExpense(CreateExpenseRequest request) {
        Group group = groupRepository.findById(request.getGroupId())
                .orElseThrow(() -> new ResourceNotFoundException("Group not found"));

        User paidBy = userRepository.findById(request.getPaidBy())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Verify paidBy is member of group
        if (!isUserInGroup(paidBy.getId(), group.getId())) {
            throw new IllegalArgumentException("User is not a member of this group");
        }

        Expense expense = new Expense();
        expense.setGroup(group);
        expense.setDescription(request.getDescription());
        expense.setAmount(request.getAmount());
        expense.setPaidBy(paidBy);
        expense.setExpenseDate(request.getExpenseDate());

        expense = expenseRepository.save(expense);

        // Create splits
        List<ExpenseSplit> splits = createSplits(expense, request.getSplits());
        expense.setSplits(new HashSet<>(splits));

        // Send notification via RabbitMQ
        sendExpenseNotification(expense);

        return convertToResponse(expense);
    }

    private List<ExpenseSplit> createSplits(Expense expense, List<SplitRequest> splitRequests) {
        List<ExpenseSplit> splits = new ArrayList<>();

        if (splitRequests.isEmpty()) {
            throw new IllegalArgumentException("At least one split is required");
        }

        SplitType splitType = splitRequests.get(0).getSplitType();

        switch (splitType) {
            case EQUAL:
                splits = createEqualSplits(expense, splitRequests);
                break;
            case EXACT:
                splits = createExactSplits(expense, splitRequests);
                break;
            case PERCENTAGE:
                splits = createPercentageSplits(expense, splitRequests);
                break;
        }

        return expenseSplitRepository.saveAll(splits);
    }

    private List<ExpenseSplit> createEqualSplits(Expense expense, List<SplitRequest> splitRequests) {
        BigDecimal splitAmount = expense.getAmount()
                .divide(BigDecimal.valueOf(splitRequests.size()), 2, RoundingMode.HALF_UP);

        return splitRequests.stream().map(sr -> {
            User user = userRepository.findById(sr.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));

            ExpenseSplit split = new ExpenseSplit();
            split.setExpense(expense);
            split.setUser(user);
            split.setAmount(splitAmount);
            split.setSplitType(SplitType.EQUAL);
            return split;
        }).collect(Collectors.toList());
    }

    private List<ExpenseSplit> createExactSplits(Expense expense, List<SplitRequest> splitRequests) {
        BigDecimal totalSplitAmount = splitRequests.stream()
                .map(SplitRequest::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalSplitAmount.compareTo(expense.getAmount()) != 0) {
            throw new IllegalArgumentException("Split amounts must equal total expense amount");
        }

        return splitRequests.stream().map(sr -> {
            User user = userRepository.findById(sr.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));

            ExpenseSplit split = new ExpenseSplit();
            split.setExpense(expense);
            split.setUser(user);
            split.setAmount(sr.getAmount());
            split.setSplitType(SplitType.EXACT);
            return split;
        }).collect(Collectors.toList());
    }

    private List<ExpenseSplit> createPercentageSplits(Expense expense, List<SplitRequest> splitRequests) {
        BigDecimal totalPercentage = splitRequests.stream()
                .map(SplitRequest::getPercentage)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalPercentage.compareTo(BigDecimal.valueOf(100)) != 0) {
            throw new IllegalArgumentException("Percentages must sum to 100");
        }

        return splitRequests.stream().map(sr -> {
            User user = userRepository.findById(sr.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));

            BigDecimal amount = expense.getAmount()
                    .multiply(sr.getPercentage())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

            ExpenseSplit split = new ExpenseSplit();
            split.setExpense(expense);
            split.setUser(user);
            split.setAmount(amount);
            split.setSplitType(SplitType.PERCENTAGE);
            return split;
        }).collect(Collectors.toList());
    }

    public List<BalanceResponse> getGroupBalances(Long groupId) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found"));

        List<Expense> expenses = expenseRepository.findByGroupId(groupId);
        Map<Long, BigDecimal> balances = new HashMap<>();

        // Initialize balances for all group members
        group.getMembers().forEach(member ->
                balances.put(member.getUser().getId(), BigDecimal.ZERO)
        );

        // Calculate balances
        for (Expense expense : expenses) {

            Long paidById = expense.getPaidBy().getId();

            // Payer gets positive balance (they are owed)
            balances.put(paidById,
                    balances.getOrDefault(paidById, BigDecimal.ZERO).add(expense.getAmount()));

            // Subtract split amounts from each participant
            for (ExpenseSplit split : expense.getSplits()) {
                Long userId = split.getUser().getId();
                balances.put(userId,
                        balances.getOrDefault(userId, BigDecimal.ZERO).subtract(split.getAmount()));
            }
        }

        // Convert to response
        return balances.entrySet().stream()
                .map(entry -> {
                    User user = userRepository.findById(entry.getKey())
                            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
                    return new BalanceResponse(
                            user.getId(),
                            user.getName(),
                            user.getEmail(),
                            entry.getValue()
                    );
                })
                .collect(Collectors.toList());
    }

    private boolean isUserInGroup(Long userId, Long groupId) {
        return groupMemberRepository.existsByUserIdAndGroupId(userId, groupId);
    }

    private void sendExpenseNotification(Expense expense) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("type", "EXPENSE_CREATED");
        notification.put("expenseId", expense.getId());
        notification.put("groupId", expense.getGroup().getId());
        notification.put("description", expense.getDescription());
        notification.put("amount", expense.getAmount());
        notification.put("paidBy", expense.getPaidBy().getName());

        rabbitTemplate.convertAndSend("expense.exchange", "expense.created", notification);
    }

    private ExpenseResponse convertToResponse(Expense expense) {
        ExpenseResponse response = new ExpenseResponse();
        response.setId(expense.getId());
        response.setGroupId(expense.getGroup().getId());
        response.setDescription(expense.getDescription());
        response.setAmount(expense.getAmount());
        response.setPaidByName(expense.getPaidBy().getName());
        response.setPaidById(expense.getPaidBy().getId());
        response.setExpenseDate(expense.getExpenseDate());
        response.setCreatedAt(expense.getCreatedAt());
        return response;
    }

    public List<ExpenseResponse> getGroupExpenses(Long groupId) {
        List<Expense> expenses = expenseRepository.findByGroupIdOrderByExpenseDateDesc(groupId);
        return expenses.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    private void publishExpenseNotification(Expense expense, String eventType) {
        try {
            // Get all group member emails
            List<String> memberEmails = groupMemberRepository
                    .findByGroupId(expense.getGroup().getId())
                    .stream()
                    .map(gm -> gm.getUser().getEmail())
                    .collect(Collectors.toList());

            // Build notification message
            ExpenseNotificationMessage message = ExpenseNotificationMessage.builder()
                    .eventType(eventType)
                    .expenseId(expense.getId())
                    .groupId(expense.getGroup().getId())
                    .groupName(expense.getGroup().getName())
                    .description(expense.getDescription())
                    .amount(expense.getAmount())
                    .paidByName(expense.getPaidBy().getName())
                    .paidByEmail(expense.getPaidBy().getEmail())
                    .memberEmails(memberEmails)
                    .timestamp(LocalDateTime.now())
                    .build();

            // Publish to RabbitMQ
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXPENSE_EXCHANGE,
                    RabbitMQConfig.EXPENSE_CREATED_KEY,
                    message
            );

            log.info("Published expense notification to RabbitMQ for expense ID: {}", expense.getId());

        } catch (Exception e) {
            // Log but don't fail the transaction
            log.error("Failed to publish expense notification: {}", e.getMessage(), e);
        }
    }


}