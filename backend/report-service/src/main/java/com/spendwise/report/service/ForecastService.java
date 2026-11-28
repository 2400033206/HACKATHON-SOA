package com.spendwise.report.service;

import com.spendwise.report.client.ExpenseClient;
import com.spendwise.report.client.PredictionClient;
import com.spendwise.report.dto.ForecastDto.ExpenseObservation;
import com.spendwise.report.dto.ForecastDto.ForecastRequest;
import com.spendwise.report.dto.ForecastDto.ForecastResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ForecastService {

    private static final int MAX_EXPENSES = 10000;

    private final ExpenseClient expenseClient;
    private final PredictionClient predictionClient;

    public ForecastResponse forecast(String authorization) {
        Map<String, Object> response = expenseClient.getExpensesForForecast(
            0, MAX_EXPENSES, authorization
        );
        Map<?, ?> page = asMap(response.get("data"), "expense page");
        Object contentValue = page.get("content");
        if (!(contentValue instanceof List<?> records)) {
            throw new IllegalStateException("Expense service returned no expense page content.");
        }

        Number totalElements = asNumber(page.get("totalElements"), "totalElements");
        if (totalElements.longValue() > MAX_EXPENSES) {
            throw new ResponseStatusException(
                HttpStatus.PAYLOAD_TOO_LARGE,
                "Forecasting is limited to the latest 10,000 expense records."
            );
        }

        List<ExpenseObservation> approvedExpenses = new ArrayList<>();
        for (Object value : records) {
            Map<?, ?> record = asMap(value, "expense record");
            if (!"APPROVED".equalsIgnoreCase(String.valueOf(record.get("status")))) {
                continue;
            }
            approvedExpenses.add(new ExpenseObservation(
                asDecimal(record.get("amount")),
                LocalDate.parse(asString(record.get("expenseDate"), "expenseDate")),
                optionalString(record.get("department"), "Unassigned"),
                optionalString(record.get("categoryName"), "Other"),
                optionalString(record.get("currency"), "INR"),
                "APPROVED"
            ));
        }

        if (approvedExpenses.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "No approved expenses are available for the forecast."
            );
        }

        return predictionClient.forecast(
            new ForecastRequest(LocalDate.now(), approvedExpenses)
        );
    }

    private static Map<?, ?> asMap(Object value, String field) {
        if (value instanceof Map<?, ?> map) {
            return map;
        }
        throw new IllegalStateException("Expense service returned an invalid " + field + ".");
    }

    private static Number asNumber(Object value, String field) {
        if (value instanceof Number number) {
            return number;
        }
        throw new IllegalStateException("Expense service returned an invalid " + field + ".");
    }

    private static BigDecimal asDecimal(Object value) {
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        throw new IllegalStateException("Expense service returned an invalid expense amount.");
    }

    private static String asString(Object value, String field) {
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        throw new IllegalStateException("Expense service returned an invalid " + field + ".");
    }

    private static String optionalString(Object value, String fallback) {
        return value instanceof String text && !text.isBlank() ? text : fallback;
    }
}
