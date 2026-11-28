package com.spendwise.expense.config;

import com.spendwise.expense.entity.Expense;
import com.spendwise.expense.entity.ExpenseStatus;
import com.spendwise.expense.repository.ExpenseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.stream.StreamSupport;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoExpenseSeederTests {

    @Mock
    private ExpenseRepository expenseRepository;

    @Test
    void seedsDemoExpensesWhenTableIsEmpty() {
        when(expenseRepository.count()).thenReturn(0L);

        new DemoExpenseSeeder(expenseRepository).run();

        verify(expenseRepository).saveAll(argThat(expenses -> {
            var seeded = StreamSupport.stream(expenses.spliterator(), false).toList();
            return seeded.size() == 12
                && seeded.stream().allMatch(expense ->
                    expense.getStatus() == ExpenseStatus.DRAFT
                        && expense.getDescription().startsWith("DEMO SAMPLE - "));
        }));
    }

    @Test
    void skipsDemoExpensesWhenTableAlreadyHasRecords() {
        when(expenseRepository.count()).thenReturn(1L);

        new DemoExpenseSeeder(expenseRepository).run();

        verify(expenseRepository, never()).saveAll(org.mockito.ArgumentMatchers.<Iterable<Expense>>any());
    }
}
