from __future__ import annotations

from collections import defaultdict
from datetime import date, timedelta

from .schemas import ForecastRequest


HISTORY_WINDOW_MONTHS = 36
FORECAST_MONTHS = 12


def _month_index(value: date) -> int:
    return value.year * 12 + value.month - 1


def _month_from_index(value: int) -> date:
    year, month = divmod(value, 12)
    return date(year, month + 1, 1)


def _next_financial_year_start(as_of_date: date) -> date:
    year = as_of_date.year if as_of_date.month < 4 else as_of_date.year + 1
    return date(year, 4, 1)


def _linear_forecast(values: list[float], positions: list[int]) -> list[float]:
    if len(values) < 3:
        average = sum(values) / len(values)
        return [round(max(0.0, average), 2) for _ in positions]

    count = len(values)
    mean_x = (count - 1) / 2
    mean_y = sum(values) / count
    variance = sum((index - mean_x) ** 2 for index in range(count))
    slope = sum(
        (index - mean_x) * (value - mean_y)
        for index, value in enumerate(values)
    ) / variance
    intercept = mean_y - slope * mean_x
    return [
        round(max(0.0, intercept + slope * position), 2)
        for position in positions
    ]


def _group_totals(
    groups: dict[tuple[str, str, str], list[float]],
    key_index: int,
) -> list[dict[str, str | float]]:
    totals: dict[tuple[str, str], float] = defaultdict(float)
    for (department, category, currency), values in groups.items():
        label = (department if key_index == 0 else category, currency)
        totals[label] += sum(values)
    label_key = "department" if key_index == 0 else "category"
    return [
        {label_key: label, "currency": currency, "forecastTotal": round(total, 2)}
        for (label, currency), total in sorted(totals.items())
    ]


def build_forecast(request: ForecastRequest) -> dict[str, object]:
    as_of_date = request.as_of_date
    window_start_index = _month_index(as_of_date) - HISTORY_WINDOW_MONTHS + 1
    approved_expenses = [
        expense
        for expense in request.expenses
        if expense.status.upper() == "APPROVED"
        and expense.expense_date <= as_of_date
        and _month_index(expense.expense_date) >= window_start_index
    ]
    if not approved_expenses:
        raise ValueError("No approved expenses in the last 36 months.")

    history_start_index = min(_month_index(item.expense_date) for item in approved_expenses)
    history_end_index = _month_index(as_of_date)
    history_month_count = history_end_index - history_start_index + 1
    financial_year_start = _next_financial_year_start(as_of_date)
    forecast_start_index = _month_index(financial_year_start)
    forecast_end = _month_from_index(forecast_start_index + FORECAST_MONTHS) - timedelta(days=1)
    historical_totals: dict[tuple[str, str, str], dict[int, float]] = defaultdict(
        lambda: defaultdict(float)
    )
    for expense in approved_expenses:
        key = (expense.department, expense.category, expense.currency)
        historical_totals[key][_month_index(expense.expense_date)] += expense.amount

    group_forecasts: dict[tuple[str, str, str], list[float]] = {}
    group_methods: dict[tuple[str, str, str], str] = {}
    monthly_by_currency: dict[tuple[str, str], float] = defaultdict(float)

    for key, monthly_totals in historical_totals.items():
        group_start_index = min(monthly_totals)
        group_history_month_count = history_end_index - group_start_index + 1
        history = [
            monthly_totals.get(group_start_index + offset, 0.0)
            for offset in range(group_history_month_count)
        ]
        forecast_positions = [
            forecast_start_index + offset - group_start_index
            for offset in range(FORECAST_MONTHS)
        ]
        forecast = _linear_forecast(history, forecast_positions)
        group_forecasts[key] = forecast
        group_methods[key] = (
            "linear_trend" if group_history_month_count >= 3 else "historical_average"
        )
        for offset, amount in enumerate(forecast):
            month = _month_from_index(forecast_start_index + offset).isoformat()[:7]
            monthly_by_currency[(key[2], month)] += amount

    monthly = [
        {
            "currency": currency,
            "month": month,
            "amount": round(amount, 2),
        }
        for (currency, month), amount in sorted(monthly_by_currency.items())
    ]
    totals_by_currency: dict[str, float] = defaultdict(float)
    for item in monthly:
        totals_by_currency[item["currency"]] += item["amount"]

    groups = [
        {
            "department": department,
            "category": category,
            "currency": currency,
            "forecastTotal": round(sum(amounts), 2),
            "historyMonths": history_end_index - min(historical_totals[(department, category, currency)]) + 1,
            "method": group_methods[(department, category, currency)],
        }
        for (department, category, currency), amounts in group_forecasts.items()
    ]
    groups.sort(key=lambda item: (-item["forecastTotal"], item["department"], item["category"]))

    return {
        "financialYear": f"FY {financial_year_start.year}-{(financial_year_start.year + 1) % 100:02d}",
        "startDate": financial_year_start.isoformat(),
        "endDate": forecast_end.isoformat(),
        "asOfDate": as_of_date.isoformat(),
        "historyStart": _month_from_index(history_start_index).isoformat(),
        "historyMonths": history_month_count,
        "modelDescription": (
            "Monthly linear trend based on approved expenses from up to 36 months of history. "
            "Estimates are floored at zero; shorter histories use the historical monthly average. "
            "Forecasts are indicative and do not account for policy or market changes."
        ),
        "totalByCurrency": [
            {"currency": currency, "amount": round(amount, 2)}
            for currency, amount in sorted(totals_by_currency.items())
        ],
        "monthlyByCurrency": monthly,
        "byDepartment": _group_totals(group_forecasts, 0),
        "byCategory": _group_totals(group_forecasts, 1),
        "groups": groups,
    }
