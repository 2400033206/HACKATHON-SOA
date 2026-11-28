package com.spendwise.budget.config;

import com.spendwise.budget.entity.Budget;
import com.spendwise.budget.repository.BudgetRepository;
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
class DemoBudgetSeederTests {

    @Mock
    private BudgetRepository budgetRepository;

    @Test
    void seedsDemoBudgetsWhenTableIsEmpty() {
        when(budgetRepository.count()).thenReturn(0L);

        new DemoBudgetSeeder(budgetRepository).run();

        verify(budgetRepository).saveAll(argThat(budgets -> {
            var seeded = StreamSupport.stream(budgets.spliterator(), false).toList();
            return seeded.size() == 12
                && seeded.stream().allMatch(budget ->
                    budget.getDepartment().equals("Demo - Engineering")
                        && budget.getSpentAmount().signum() == 0);
        }));
    }

    @Test
    void skipsDemoBudgetsWhenTableAlreadyHasRecords() {
        when(budgetRepository.count()).thenReturn(1L);

        new DemoBudgetSeeder(budgetRepository).run();

        verify(budgetRepository, never()).saveAll(org.mockito.ArgumentMatchers.<Iterable<Budget>>any());
    }
}
