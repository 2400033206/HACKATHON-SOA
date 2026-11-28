package com.spendwise.budget.config;

import com.spendwise.budget.entity.Budget;
import com.spendwise.budget.entity.BudgetStatus;
import com.spendwise.budget.repository.BudgetRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DemoBudgetSeeder implements CommandLineRunner {

    private static final String DEMO_DEPARTMENT = "Demo - Engineering";

    private final BudgetRepository budgetRepository;

    @Override
    public void run(String... args) {
        if (budgetRepository.count() > 0) {
            log.info("Budget records already exist; skipping demo budget seeding.");
            return;
        }

        budgetRepository.saveAll(List.of(
            sample(7L, "Office Supplies", 2025, 12, "18000"),
            sample(5L, "Software", 2026, 1, "45000"),
            sample(1L, "Travel", 2026, 2, "85000"),
            sample(2L, "Accommodation", 2026, 3, "40000"),
            sample(3L, "Food", 2026, 4, "22000"),
            sample(4L, "Transportation", 2026, 5, "30000"),
            sample(6L, "Equipment", 2026, 6, "100000"),
            sample(8L, "Training", 2026, 7, "40000"),
            sample(9L, "Communication", 2026, 8, "15000"),
            sample(10L, "Other", 2026, 9, "30000"),
            sample(1L, "Travel", 2026, 10, "80000"),
            sample(5L, "Software", 2026, 11, "45000")
        ));
        log.info("Seeded 12 demo monthly budgets.");
    }

    private Budget sample(Long categoryId, String categoryName, int year, int month, String allocation) {
        BigDecimal allocatedAmount = new BigDecimal(allocation);
        return Budget.builder()
            .department(DEMO_DEPARTMENT)
            .categoryId(categoryId)
            .categoryName(categoryName)
            .financialYear(year)
            .month(month)
            .allocatedAmount(allocatedAmount)
            .spentAmount(BigDecimal.ZERO)
            .remainingAmount(allocatedAmount)
            .utilizationPercentage(BigDecimal.ZERO)
            .status(BudgetStatus.NORMAL)
            .build();
    }
}
