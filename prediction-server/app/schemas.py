from datetime import date

from pydantic import BaseModel, ConfigDict, Field, field_validator


class ExpenseRecord(BaseModel):
    model_config = ConfigDict(populate_by_name=True, extra="ignore")

    amount: float = Field(ge=0, allow_inf_nan=False)
    expense_date: date = Field(alias="expenseDate")
    department: str = "Unassigned"
    category: str = Field(default="Other", alias="categoryName")
    currency: str = Field(default="INR", min_length=3, max_length=3, pattern=r"^[A-Za-z]{3}$")
    status: str = "APPROVED"

    @field_validator("currency")
    @classmethod
    def normalize_currency(cls, value: str) -> str:
        return value.upper()


class ForecastRequest(BaseModel):
    model_config = ConfigDict(populate_by_name=True, extra="forbid")

    as_of_date: date = Field(alias="asOfDate")
    expenses: list[ExpenseRecord] = Field(max_length=10000)
