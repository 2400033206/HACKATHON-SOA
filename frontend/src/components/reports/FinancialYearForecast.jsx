import { useEffect, useState } from "react";
import { reportAPI } from "../../api/reports";
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";

const SAMPLE_MONTHLY_AMOUNTS = [
  { budget: 140000, projectedSpend: 122000 },
  { budget: 140000, projectedSpend: 132000 },
  { budget: 145000, projectedSpend: 142000 },
  { budget: 145000, projectedSpend: 138000 },
  { budget: 150000, projectedSpend: 150000 },
  { budget: 150000, projectedSpend: 145000 },
  { budget: 150000, projectedSpend: 139000 },
  { budget: 150000, projectedSpend: 147000 },
  { budget: 155000, projectedSpend: 155000 },
  { budget: 155000, projectedSpend: 150000 },
  { budget: 160000, projectedSpend: 161000 },
  { budget: 170000, projectedSpend: 168000 },
];

function formatAmount(amount, currency) {
  return `${currency} ${Number(amount || 0).toLocaleString("en-IN", {
    maximumFractionDigits: 0,
  })}`;
}

function getSampleForecast() {
  const now = new Date();
  const startYear = now.getMonth() >= 3 ? now.getFullYear() + 1 : now.getFullYear();
  const monthly = SAMPLE_MONTHLY_AMOUNTS.map((amounts, index) => ({
    ...amounts,
    label: new Intl.DateTimeFormat("en-IN", { month: "short" })
      .format(new Date(startYear, 3 + index, 1)),
  }));
  const budgetTotal = monthly.reduce((total, item) => total + item.budget, 0);
  const projectedTotal = monthly.reduce((total, item) => total + item.projectedSpend, 0);

  return {
    financialYear: `FY ${startYear}-${String(startYear + 1).slice(-2)}`,
    monthly,
    budgetTotal,
    projectedTotal,
  };
}

function IllustrativeSampleForecast() {
  const sample = getSampleForecast();
  const buffer = sample.budgetTotal - sample.projectedTotal;

  return (
    <>
      <div className="alert alert-info" role="status" style={{ margin: "12px 0" }}>
        No approved expenses are available yet. This illustrative sample is for planning
        purposes only and is not based on your organization&apos;s records.
      </div>
      <div className="card-title" style={{ margin: "16px 0 4px" }}>
        Sample future budget · {sample.financialYear}
      </div>
      <div style={{ color: "var(--text-muted)", fontSize: 12, marginBottom: 8 }}>
        Example monthly budget compared with projected spend (INR)
      </div>
      <div className="stats-grid" style={{ margin: "16px 0" }}>
        {[
          ["Example annual budget", sample.budgetTotal],
          ["Example projected spend", sample.projectedTotal],
          ["Example remaining buffer", buffer],
        ].map(([label, amount]) => (
          <div className="stat-card" key={label}>
            <div className="stat-icon purple">FY</div>
            <div>
              <div className="stat-value">{formatAmount(amount, "INR")}</div>
              <div className="stat-label">{label}</div>
            </div>
          </div>
        ))}
      </div>
      <ResponsiveContainer width="100%" height={280}>
        <BarChart data={sample.monthly}>
          <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" />
          <XAxis dataKey="label" tick={{ fill: "var(--text-muted)", fontSize: 11 }} />
          <YAxis
            tick={{ fill: "var(--text-muted)", fontSize: 11 }}
            tickFormatter={value => `${(value / 1000).toFixed(0)}K`}
          />
          <Tooltip
            formatter={(value, name) => [formatAmount(value, "INR"), name]}
            contentStyle={{
              background: "var(--bg-elevated)",
              border: "1px solid var(--border)",
              borderRadius: 8,
            }}
          />
          <Legend />
          <Bar dataKey="budget" name="Sample budget" fill="#60a5fa" radius={[4, 4, 0, 0]} />
          <Bar
            dataKey="projectedSpend"
            name="Sample projected spend"
            fill="#8b5cf6"
            radius={[4, 4, 0, 0]}
          />
        </BarChart>
      </ResponsiveContainer>
      <p style={{ color: "var(--text-muted)", fontSize: 12, margin: "12px 0 0" }}>
        Submit and approve expenses to replace this example with a forecast based on actual
        approved expense history.
      </p>
    </>
  );
}

function monthLabel(value) {
  return new Intl.DateTimeFormat("en-IN", { month: "short", year: "2-digit" })
    .format(new Date(`${value}-01T00:00:00`));
}

export default function FinancialYearForecast() {
  const [forecast, setForecast] = useState(null);
  const [currency, setCurrency] = useState("");
  const [error, setError] = useState("");
  const [noHistory, setNoHistory] = useState(false);

  useEffect(() => {
    reportAPI.getForecast()
      .then(response => {
        if (!response.data?.data) {
          throw new Error("The forecast service returned no forecast data.");
        }
        setForecast(response.data.data);
      })
      .catch(requestError => {
        if (requestError.response?.status === 422) {
          setNoHistory(true);
          return;
        }
        setError(
          requestError.response?.data?.message
          || requestError.response?.data?.detail
          || requestError.message
          || "Unable to load the financial-year forecast."
        );
      });
  }, []);

  const totals = forecast?.totalByCurrency || [];
  const selectedCurrency = totals.some(item => item.currency === currency)
    ? currency
    : totals[0]?.currency || "";
  const monthly = (forecast?.monthlyByCurrency || [])
    .filter(item => item.currency === selectedCurrency)
    .map(item => ({ ...item, label: monthLabel(item.month) }));
  const departments = (forecast?.byDepartment || [])
    .filter(item => item.currency === selectedCurrency);
  const categories = (forecast?.byCategory || [])
    .filter(item => item.currency === selectedCurrency);

  return (
    <section className="card" style={{ marginBottom: 20 }}>
      <div className="card-header" style={{ marginBottom: 8 }}>
        <div>
          <div className="card-title">Next Financial Year Forecast</div>
          {forecast && (
            <div style={{ color: "var(--text-muted)", fontSize: 12, marginTop: 4 }}>
              {forecast.financialYear} · {forecast.startDate} to {forecast.endDate}
            </div>
          )}
        </div>
        {totals.length > 1 && (
          <select
            className="form-input"
            aria-label="Forecast currency"
            value={selectedCurrency}
            onChange={event => setCurrency(event.target.value)}
            style={{ width: "auto", minWidth: 100 }}
          >
            {totals.map(item => (
              <option key={item.currency} value={item.currency}>{item.currency}</option>
            ))}
          </select>
        )}
      </div>

      {error ? (
        <div className="alert alert-error" role="alert">{error}</div>
      ) : noHistory ? (
        <IllustrativeSampleForecast />
      ) : !forecast ? (
        <div style={{ color: "var(--text-muted)", padding: "20px 0" }}>Loading forecast…</div>
      ) : (
        <>
          <div className="stats-grid" style={{ margin: "16px 0" }}>
            {totals.map(item => (
              <div className="stat-card" key={item.currency}>
                <div className="stat-icon purple">FY</div>
                <div>
                  <div className="stat-value">{formatAmount(item.amount, item.currency)}</div>
                  <div className="stat-label">Forecast total · {item.currency}</div>
                </div>
              </div>
            ))}
          </div>

          {monthly.length > 0 ? (
            <ResponsiveContainer width="100%" height={250}>
              <AreaChart data={monthly}>
                <defs>
                  <linearGradient id="fyForecast" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#8b5cf6" stopOpacity={0.3} />
                    <stop offset="95%" stopColor="#8b5cf6" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="var(--border)" />
                <XAxis dataKey="label" tick={{ fill: "var(--text-muted)", fontSize: 11 }} />
                <YAxis
                  tick={{ fill: "var(--text-muted)", fontSize: 11 }}
                  tickFormatter={value => `${(value / 1000).toFixed(0)}K`}
                />
                <Tooltip
                  formatter={value => [formatAmount(value, selectedCurrency), "Forecast"]}
                  contentStyle={{
                    background: "var(--bg-elevated)",
                    border: "1px solid var(--border)",
                    borderRadius: 8,
                  }}
                />
                <Area
                  type="monotone"
                  dataKey="amount"
                  name="Forecast"
                  stroke="#8b5cf6"
                  fill="url(#fyForecast)"
                  strokeWidth={2}
                />
              </AreaChart>
            </ResponsiveContainer>
          ) : (
            <div style={{ color: "var(--text-muted)", padding: "20px 0" }}>
              No forecast history available for this currency.
            </div>
          )}

          <div className="chart-grid" style={{ marginTop: 16 }}>
            {[["By department", departments, "department"], ["By category", categories, "category"]].map(
              ([title, items, label]) => (
                <div className="card chart-card" key={title}>
                  <div className="card-title" style={{ marginBottom: 12 }}>{title}</div>
                  {items.length ? (
                    <div className="table-wrap">
                      <table>
                        <thead><tr><th>{title.slice(3)}</th><th>Forecast</th></tr></thead>
                        <tbody>
                          {items.slice(0, 6).map(item => (
                            <tr key={item[label]}>
                              <td>{item[label]}</td>
                              <td>{formatAmount(item.forecastTotal, item.currency)}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  ) : (
                    <div style={{ color: "var(--text-muted)" }}>No forecast breakdown available.</div>
                  )}
                </div>
              )
            )}
          </div>
          <p style={{ color: "var(--text-muted)", fontSize: 12, margin: "12px 0 0" }}>
            {forecast.modelDescription}
          </p>
        </>
      )}
    </section>
  );
}
