package com.spendwise.expense.config;

import com.spendwise.expense.entity.Expense;
import com.spendwise.expense.entity.ExpenseStatus;
import com.spendwise.expense.repository.ExpenseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DemoExpenseSeeder implements CommandLineRunner {

    private static final String DEMO_DEPARTMENT = "Demo - Engineering";

    private final ExpenseRepository expenseRepository;

    @Override
    public void run(String... args) {
        if (expenseRepository.count() > 0) {
            log.info("Expense records already exist; skipping demo expense seeding.");
            return;
        }

        expenseRepository.saveAll(List.of(
            sample("EXP-DEMO-2025-12", 7L, "Office Supplies", "8600", LocalDate.of(2025, 12, 15), "Dec 2025 office supplies"),
            sample("EXP-DEMO-2026-01", 5L, "Software", "24900", LocalDate.of(2026, 1, 18), "Jan 2026 software subscription"),
            sample("EXP-DEMO-2026-02", 1L, "Travel", "42600", LocalDate.of(2026, 2, 9), "Feb 2026 business travel"),
            sample("EXP-DEMO-2026-03", 2L, "Accommodation", "18500", LocalDate.of(2026, 3, 11), "Mar 2026 accommodation"),
            sample("EXP-DEMO-2026-04", 3L, "Food", "7200", LocalDate.of(2026, 4, 14), "Apr 2026 team meal"),
            sample("EXP-DEMO-2026-05", 4L, "Transportation", "9800", LocalDate.of(2026, 5, 7), "May 2026 local transportation"),
            sample("EXP-DEMO-2026-06", 6L, "Equipment", "58000", LocalDate.of(2026, 6, 16), "Jun 2026 work equipment"),
            sample("EXP-DEMO-2026-07", 8L, "Training", "16500", LocalDate.of(2026, 7, 20), "Jul 2026 professional training"),
            sample("EXP-DEMO-2026-08", 9L, "Communication", "4500", LocalDate.of(2026, 8, 12), "Aug 2026 communication service"),
            sample("EXP-DEMO-2026-09", 10L, "Other", "12400", LocalDate.of(2026, 9, 17), "Sep 2026 office expense"),
            sample("EXP-DEMO-2026-10", 1L, "Travel", "31200", LocalDate.of(2026, 10, 6), "Oct 2026 business travel"),
            sample("EXP-DEMO-2026-11", 5L, "Software", "19900", LocalDate.of(2026, 11, 11), "Nov 2026 software subscription")
        ));
        log.info("Seeded 12 demo expense records.");
    }

    private Expense sample(
            String expenseNumber,
            Long categoryId,
            String categoryName,
            String amount,
            LocalDate expenseDate,
            String description) {
        return Expense.builder()
            .expenseNumber(expenseNumber)
            .employeeId(0L)
            .employeeName("Demo Employee")
            .employeeEmail("demo@spendwise.com")
            .department(DEMO_DEPARTMENT)
            .amount(new BigDecimal(amount))
            .currency("INR")
            .description("DEMO SAMPLE - " + description)
            .categoryId(categoryId)
            .categoryName(categoryName)
            .expenseDate(expenseDate)
            .notes("Illustrative demo record only; not an actual expense.")
            .status(ExpenseStatus.DRAFT)
            .build();
    }
}
