import unittest
from datetime import date

from app.forecasting import build_forecast
from app.schemas import ExpenseRecord, ForecastRequest


class ForecastingTests(unittest.TestCase):
    def test_forecasts_the_next_april_to_march_year_and_keeps_currencies_separate(self):
        request = ForecastRequest(
            asOfDate="2026-11-28",
            expenses=[
                ExpenseRecord(
                    amount=100,
                    expenseDate="2026-09-10",
                    department="Engineering",
                    categoryName="Travel",
                    currency="INR",
                ),
                ExpenseRecord(
                    amount=200,
                    expenseDate="2026-10-10",
                    department="Engineering",
                    categoryName="Travel",
                    currency="INR",
                ),
                ExpenseRecord(
                    amount=50,
                    expenseDate="2026-10-12",
                    department="Engineering",
                    categoryName="Travel",
                    currency="USD",
                ),
                ExpenseRecord(
                    amount=900,
                    expenseDate="2026-11-01",
                    department="Engineering",
                    categoryName="Travel",
                    status="SUBMITTED",
                ),
            ],
        )

        result = build_forecast(request)

        self.assertEqual(result["financialYear"], "FY 2027-28")
        self.assertEqual(result["startDate"], "2027-04-01")
        self.assertEqual(result["endDate"], "2028-03-31")
        self.assertEqual(
            {item["currency"] for item in result["totalByCurrency"]},
            {"INR", "USD"},
        )
        self.assertEqual(len(result["monthlyByCurrency"]), 24)
        self.assertEqual(
            sum(group["forecastTotal"] for group in result["groups"]),
            sum(total["amount"] for total in result["totalByCurrency"]),
        )

    def test_rejects_forecast_without_approved_history(self):
        request = ForecastRequest(
            asOfDate="2026-11-28",
            expenses=[
                ExpenseRecord(
                    amount=100,
                    expenseDate="2026-10-10",
                    status="SUBMITTED",
                )
            ],
        )

        with self.assertRaisesRegex(ValueError, "No approved expenses"):
            build_forecast(request)

    def test_does_not_use_expenses_after_the_as_of_date(self):
        request = ForecastRequest(
            asOfDate=date(2026, 3, 10),
            expenses=[
                ExpenseRecord(
                    amount=100,
                    expenseDate=date(2026, 2, 10),
                ),
                ExpenseRecord(
                    amount=1000,
                    expenseDate=date(2026, 4, 10),
                ),
            ],
        )

        result = build_forecast(request)

        self.assertEqual(result["financialYear"], "FY 2026-27")
        self.assertEqual(result["historyMonths"], 2)
        self.assertEqual(result["groups"][0]["forecastTotal"], 600)

    def test_new_category_uses_its_own_short_history(self):
        request = ForecastRequest(
            asOfDate="2026-11-28",
            expenses=[
                ExpenseRecord(
                    amount=10,
                    expenseDate="2024-01-10",
                    categoryName="Existing",
                ),
                ExpenseRecord(
                    amount=100,
                    expenseDate="2026-11-01",
                    categoryName="New",
                ),
            ],
        )

        result = build_forecast(request)
        new_category = next(group for group in result["groups"] if group["category"] == "New")

        self.assertEqual(new_category["historyMonths"], 1)
        self.assertEqual(new_category["method"], "historical_average")
        self.assertEqual(new_category["forecastTotal"], 1200)


if __name__ == "__main__":
    unittest.main()
