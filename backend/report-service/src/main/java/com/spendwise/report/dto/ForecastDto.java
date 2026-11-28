package com.spendwise.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ForecastDto {

    private ForecastDto() {}

    public record ExpenseObservation(
        BigDecimal amount,
        LocalDate expenseDate,
        String department,
        String categoryName,
        String currency,
        String status
    ) {}

    public record ForecastRequest(LocalDate asOfDate, List<ExpenseObservation> expenses) {}

    public record ForecastResponse(
        String financialYear,
        LocalDate startDate,
        LocalDate endDate,
        LocalDate asOfDate,
        LocalDate historyStart,
        int historyMonths,
        String modelDescription,
        List<CurrencyTotal> totalByCurrency,
        List<MonthlyCurrencyTotal> monthlyByCurrency,
        List<DepartmentForecast> byDepartment,
        List<CategoryForecast> byCategory,
        List<GroupForecast> groups
    ) {}

    public record CurrencyTotal(String currency, BigDecimal amount) {}

    public record MonthlyCurrencyTotal(String currency, String month, BigDecimal amount) {}

    public record DepartmentForecast(String department, String currency, BigDecimal forecastTotal) {}

    public record CategoryForecast(String category, String currency, BigDecimal forecastTotal) {}

    public record GroupForecast(
        String department,
        String category,
        String currency,
        BigDecimal forecastTotal,
        int historyMonths,
        String method
    ) {}
}
