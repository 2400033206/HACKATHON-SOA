package com.spendwise.report.service;

import com.spendwise.report.client.ExpenseClient;
import com.spendwise.report.client.PredictionClient;
import com.spendwise.report.dto.ForecastDto.ExpenseObservation;
import com.spendwise.report.dto.ForecastDto.ForecastRequest;
import com.spendwise.report.dto.ForecastDto.ForecastResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ForecastServiceTests {

    private final ExpenseClient expenseClient = mock(ExpenseClient.class);
    private final PredictionClient predictionClient = mock(PredictionClient.class);
    private final ForecastService forecastService = new ForecastService(expenseClient, predictionClient);

    @Test
    void forwardsOnlyApprovedExpenseFieldsAndAuthorization() {
        Map<String, Object> approved = Map.of(
            "amount", new BigDecimal("1250.50"),
            "expenseDate", "2026-09-10",
            "department", "Engineering",
            "categoryName", "Travel",
            "currency", "INR",
            "status", "APPROVED",
            "employeeName", "Not forwarded"
        );
        Map<String, Object> submitted = Map.of(
            "amount", new BigDecimal("500"),
            "expenseDate", "2026-10-10",
            "department", "Engineering",
            "categoryName", "Travel",
            "currency", "INR",
            "status", "SUBMITTED"
        );
        when(expenseClient.getExpensesForForecast(0, 10000, "Bearer token"))
            .thenReturn(Map.of(
                "data",
                Map.of("content", List.of(approved, submitted), "totalElements", 2)
            ));

        ForecastResponse expected = new ForecastResponse(
            "FY 2027-28",
            LocalDate.of(2027, 4, 1),
            LocalDate.of(2028, 3, 31),
            LocalDate.of(2026, 11, 28),
            LocalDate.of(2026, 9, 1),
            3,
            "monthly trend",
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of()
        );
        when(predictionClient.forecast(any(ForecastRequest.class))).thenReturn(expected);

        ForecastResponse actual = forecastService.forecast("Bearer token");

        assertSame(expected, actual);
        ArgumentCaptor<ForecastRequest> request = ArgumentCaptor.forClass(ForecastRequest.class);
        verify(predictionClient).forecast(request.capture());
        assertEquals(1, request.getValue().expenses().size());
        assertEquals(
            new ExpenseObservation(
                new BigDecimal("1250.50"),
                LocalDate.of(2026, 9, 10),
                "Engineering",
                "Travel",
                "INR",
                "APPROVED"
            ),
            request.getValue().expenses().get(0)
        );
        verify(expenseClient).getExpensesForForecast(0, 10000, "Bearer token");
    }

    @Test
    void refusesToForecastMoreThanTheSupportedExpenseLimit() {
        when(expenseClient.getExpensesForForecast(0, 10000, "Bearer token"))
            .thenReturn(Map.of(
                "data",
                Map.of("content", List.of(), "totalElements", 10001)
            ));

        assertThrows(
            ResponseStatusException.class,
            () -> forecastService.forecast("Bearer token")
        );
        verify(predictionClient, never()).forecast(any(ForecastRequest.class));
    }

    @Test
    void reportsWhenThereIsNoApprovedExpenseHistory() {
        when(expenseClient.getExpensesForForecast(0, 10000, "Bearer token"))
            .thenReturn(Map.of(
                "data",
                Map.of("content", List.of(), "totalElements", 0)
            ));

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> forecastService.forecast("Bearer token")
        );

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, error.getStatusCode());
        verify(predictionClient, never()).forecast(any(ForecastRequest.class));
    }
}
