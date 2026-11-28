from fastapi import FastAPI, HTTPException
from .forecasting import build_forecast
from .schemas import ForecastRequest

app = FastAPI(
    title="SpendWise Financial Forecast API",
    description="Statistical next-financial-year forecasts from approved expense history.",
    version="1.0.0",
)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP"}


@app.post("/forecast")
def forecast(request: ForecastRequest) -> dict[str, object]:
    try:
        return build_forecast(request)
    except ValueError as error:
        raise HTTPException(status_code=422, detail=str(error)) from error
